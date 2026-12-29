package skindeep;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import org.jetbrains.annotations.Nullable;
import skindeep.blank.TheBlank;

/** Right-clicks. These run before the block's own, so a Peeler can work on a furnace without opening it. */
final class FaceInteractions {
	private FaceInteractions() {
	}

	static void register() {
		UseBlockCallback.EVENT.register(FaceInteractions::onUseBlock);
		UseEntityCallback.EVENT.register(FaceInteractions::onUseEntity);
	}

	private static InteractionResult onUseEntity(Player player, Level level, InteractionHand hand, Entity entity, @Nullable EntityHitResult hit) {
		if (player.isSpectator() || !(entity instanceof Mob mob) || !mob.isAlive()) {
			return InteractionResult.PASS;
		}
		ItemStack stack = player.getItemInHand(hand);
		if (mob instanceof TheBlank blank) {
			return onUseBlank(player, level, blank, stack);
		}
		if (stack.getItem() instanceof MobFaceItem item && MobFaces.lost(mob) != null) {
			if (!level.isClientSide && giveBack(player, mob, item.face())) {
				stack.consume(1, player);
			}
			return InteractionResult.SUCCESS;
		}
		if (stack.getItem() instanceof PeelerItem) {
			if (!level.isClientSide) {
				usePeeler(player, mob, stack);
			}
			// Leaves riding, trading and so on alone for mobs a Peeler can't do anything with.
			return MobFace.of(mob.getType()) == null ? InteractionResult.PASS : InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}

	/** The Blank can be peeled again and again, and takes any face it is offered. */
	private static InteractionResult onUseBlank(Player player, Level level, TheBlank blank, ItemStack stack) {
		boolean offered = stack.getItem() instanceof MobFaceItem || stack.has(ModContent.HELD_MOB_FACE);
		if (!offered && !(stack.getItem() instanceof PeelerItem)) {
			return InteractionResult.PASS;
		}
		if (level.isClientSide) {
			return InteractionResult.SUCCESS;
		}
		if (offered && blank.hasFace()) {
			tell(player, "message.skindeep.mob_has_face");
		} else if (stack.has(ModContent.HELD_MOB_FACE)) {
			blank.putOn(ModContent.looseFace(stack.remove(ModContent.HELD_MOB_FACE)));
		} else if (offered) {
			blank.putOn(stack.consumeAndReturn(1, player));
		} else if (stack.has(ModContent.HELD_FACE)) {
			tell(player, "message.skindeep.block_face_on_mob");
		} else if (blank.hasFace()) {
			player.getInventory().placeItemBackInInventory(blank.peel());
		} else {
			tell(player, "message.skindeep.already_faceless");
		}
		return InteractionResult.SUCCESS;
	}

	private static void usePeeler(Player player, Mob mob, ItemStack peeler) {
		MobFace held = peeler.get(ModContent.HELD_MOB_FACE);
		if (held != null) {
			if (giveBack(player, mob, held)) {
				peeler.remove(ModContent.HELD_MOB_FACE);
			}
		} else if (peeler.has(ModContent.HELD_FACE)) {
			tell(player, "message.skindeep.block_face_on_mob");
		} else {
			boolean faceless = MobFaces.lost(mob) != null;
			MobFace peeled = MobFaces.peel(mob);
			if (peeled != null) {
				peeler.set(ModContent.HELD_MOB_FACE, peeled);
			} else {
				tell(player, faceless ? "message.skindeep.already_faceless" : "message.skindeep.wont_come_off");
			}
		}
	}

	private static boolean giveBack(Player player, Mob mob, MobFace face) {
		if (MobFaces.giveBack(mob, face)) {
			return true;
		}
		tell(player, MobFaces.lost(mob) == null ? "message.skindeep.mob_has_face" : "message.skindeep.not_its_face");
		return false;
	}

	private static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		if (player.isSpectator()) {
			return InteractionResult.PASS;
		}
		ItemStack stack = player.getItemInHand(hand);
		BlockPos pos = hit.getBlockPos();
		Direction side = hit.getDirection();

		if (stack.getItem() instanceof PeelerItem || stack.getItem() instanceof FaceItem) {
			if (!player.mayUseItemAt(pos, side, stack) || !level.mayInteract(player, pos)) {
				return InteractionResult.FAIL;
			}
			if (level instanceof ServerLevel serverLevel) {
				if (stack.getItem() instanceof FaceItem face) {
					if (stick(player, serverLevel, pos, side, face.type())) {
						stack.consume(1, player);
					}
				} else {
					usePeeler(player, serverLevel, stack, pos, side);
				}
			}
			return InteractionResult.SUCCESS;
		}

		FaceType face = Faces.get(level, pos, side);
		// Sneaking with something in hand places blocks against the face, just like a normal furnace.
		boolean placing = player.isSecondaryUseActive() && !(player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty());
		if (face == null || placing) {
			return InteractionResult.PASS;
		}
		if (face == FaceType.TNT && (stack.is(Items.FLINT_AND_STEEL) || stack.is(Items.FIRE_CHARGE))) {
			if (level instanceof ServerLevel serverLevel && level.mayInteract(player, pos)) {
				player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
				FaceTnt.light(serverLevel, pos, side, player);
				if (stack.is(Items.FLINT_AND_STEEL)) {
					stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
				} else {
					stack.consume(1, player);
				}
			}
			return InteractionResult.SUCCESS;
		}
		if (face.opens()) {
			if (!level.isClientSide) {
				open(player, level, pos, side);
			}
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}

	private static void open(Player player, Level level, BlockPos pos, Direction side) {
		StuckFace face = Faces.getStuck(level, pos, side);
		if (face == null) {
			return;
		}
		if (face.type() == FaceType.CRAFTING_TABLE) {
			player.openMenu(new SimpleMenuProvider((id, inventory, user) -> new CraftingMenu(id, inventory, ContainerLevelAccess.create(level, pos)) {
				@Override
				public boolean stillValid(Player user) {
					return Faces.getStuck(level, pos, side) == face && user.canInteractWithBlock(pos, 4.0);
				}
			}, Component.translatable("container.crafting")));
			player.awardStat(Stats.INTERACT_WITH_CRAFTING_TABLE);
		} else if (face.container() != null) {
			player.openMenu(face.container());
		}
	}

	private static void usePeeler(Player player, ServerLevel level, ItemStack peeler, BlockPos pos, Direction side) {
		if (peeler.has(ModContent.HELD_MOB_FACE)) {
			tell(player, "message.skindeep.mob_face_on_block");
			return;
		}
		FaceType held = peeler.get(ModContent.HELD_FACE);
		if (held != null) {
			if (stick(player, level, pos, side, held)) {
				peeler.remove(ModContent.HELD_FACE);
			}
			return;
		}
		FaceType peeled = Faces.peel(level, pos, side);
		if (peeled != null) {
			peeler.set(ModContent.HELD_FACE, peeled);
		} else {
			boolean wrongSide = FaceType.from(level.getBlockState(pos)) != null;
			tell(player, wrongSide ? "message.skindeep.wrong_side" : "message.skindeep.nothing_to_peel");
		}
	}

	private static boolean stick(Player player, ServerLevel level, BlockPos pos, Direction side, FaceType type) {
		if (Faces.stick(level, pos, side, type)) {
			return true;
		}
		tell(player, Faces.get(level, pos, side) != null ? "message.skindeep.already_has_face" : "message.skindeep.wont_stick");
		return false;
	}

	private static void tell(Player player, String key) {
		player.displayClientMessage(Component.translatable(key), true);
	}
}
