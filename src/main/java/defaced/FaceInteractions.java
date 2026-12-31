package defaced;

import defaced.blank.TheBlank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

/** Right-clicks, on both sides. Anything but PASS is final. These run before the block's own, so a Peeler can work on a furnace without opening it. */
public final class FaceInteractions {
	private FaceInteractions() {
	}

	public static InteractionResult onUseEntity(Player player, Level level, InteractionHand hand, Entity entity) {
		if (player.isSpectator() || !(entity instanceof Mob mob) || !mob.isAlive()) {
			return InteractionResult.PASS;
		}
		ItemStack stack = player.getItemInHand(hand);
		if (mob instanceof TheBlank blank) {
			return onUseBlank(player, level, blank, stack);
		}
		if (stack.getItem() instanceof MobFaceItem item && MobFaces.lost(mob) != null) {
			if (!level.isClientSide() && giveBack(player, mob, item.face())) {
				Compat.useOne(stack, player);
			}
			return InteractionResult.SUCCESS;
		}
		if (stack.getItem() instanceof PeelerItem) {
			if (!level.isClientSide()) {
				usePeeler(player, mob, stack);
			}
			// Leaves riding, trading and so on alone for mobs a Peeler can't do anything with.
			return MobFace.of(mob.getType()) == null ? InteractionResult.PASS : InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}

	/** The Blank can be peeled again and again, and takes any face it is offered. */
	private static InteractionResult onUseBlank(Player player, Level level, TheBlank blank, ItemStack stack) {
		boolean offered = stack.getItem() instanceof MobFaceItem || HeldFace.mob(stack) != null;
		if (!offered && !(stack.getItem() instanceof PeelerItem)) {
			return InteractionResult.PASS;
		}
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (offered && blank.hasFace()) {
			tell(player, "message.defaced.mob_has_face");
		} else if (HeldFace.mob(stack) != null) {
			blank.putOn(HeldFace.asItem(stack));
			HeldFace.clear(stack);
		} else if (offered) {
			blank.putOn(Compat.useOne(stack, player));
		} else if (HeldFace.block(stack) != null) {
			tell(player, "message.defaced.block_face_on_mob");
		} else if (blank.hasFace()) {
			Compat.give(player, blank.peel());
		} else {
			tell(player, "message.defaced.already_faceless");
		}
		return InteractionResult.SUCCESS;
	}

	private static void usePeeler(Player player, Mob mob, ItemStack peeler) {
		MobFace held = HeldFace.mob(peeler);
		if (held != null) {
			if (giveBack(player, mob, held)) {
				HeldFace.clear(peeler);
			}
		} else if (HeldFace.block(peeler) != null) {
			tell(player, "message.defaced.block_face_on_mob");
		} else {
			boolean faceless = MobFaces.lost(mob) != null;
			MobFace peeled = MobFaces.peel(mob);
			if (peeled != null) {
				HeldFace.set(peeler, peeled);
			} else {
				tell(player, faceless ? "message.defaced.already_faceless" : "message.defaced.wont_come_off");
			}
		}
	}

	private static boolean giveBack(Player player, Mob mob, MobFace face) {
		if (MobFaces.giveBack(mob, face)) {
			return true;
		}
		tell(player, MobFaces.lost(mob) == null ? "message.defaced.mob_has_face" : "message.defaced.not_its_face");
		return false;
	}

	public static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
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
						Compat.useOne(stack, player);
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
				if (!FaceTnt.light(serverLevel, pos, side, player)) {
					// The only thing that can stop it here is the game rule, which older versions don't have.
					tell(player, "block.minecraft.tnt.disabled");
					return InteractionResult.SUCCESS;
				}
				player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
				if (stack.is(Items.FLINT_AND_STEEL)) {
					//? if >=26 {
					/*stack.hurtAndBreak(1, player, hand);
					*///?} elif >=1.21 {
					stack.hurtAndBreak(1, player, net.minecraft.world.entity.LivingEntity.getSlotForHand(hand));
					//?} else {
					/*stack.hurtAndBreak(1, player, user -> user.broadcastBreakEvent(hand));
					*///?}
				} else {
					Compat.useOne(stack, player);
				}
			}
			return InteractionResult.SUCCESS;
		}
		if (face.opens()) {
			if (!level.isClientSide()) {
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
			player.openMenu(new SimpleMenuProvider((id, inventory, user) -> new CraftingFaceMenu(id, inventory, level, pos, side, face),
				Component.translatable("container.crafting")));
			player.awardStat(Stats.INTERACT_WITH_CRAFTING_TABLE);
		} else if (face.container() != null) {
			player.openMenu(face.container());
		}
	}

	private static void usePeeler(Player player, ServerLevel level, ItemStack peeler, BlockPos pos, Direction side) {
		if (HeldFace.mob(peeler) != null) {
			tell(player, "message.defaced.mob_face_on_block");
			return;
		}
		FaceType held = HeldFace.block(peeler);
		if (held != null) {
			if (stick(player, level, pos, side, held)) {
				HeldFace.clear(peeler);
			}
			return;
		}
		FaceType peeled = Faces.peel(level, pos, side);
		if (peeled != null) {
			HeldFace.set(peeler, peeled);
		} else {
			boolean wrongSide = FaceType.from(level.getBlockState(pos)) != null;
			tell(player, wrongSide ? "message.defaced.wrong_side" : "message.defaced.nothing_to_peel");
		}
	}

	private static boolean stick(Player player, ServerLevel level, BlockPos pos, Direction side, FaceType type) {
		if (Faces.stick(level, pos, side, type)) {
			return true;
		}
		tell(player, Faces.get(level, pos, side) != null ? "message.defaced.already_has_face" : "message.defaced.wont_stick");
		return false;
	}

	private static void tell(Player player, String key) {
		Compat.tell(player, Component.translatable(key));
	}

	/** Closes once the face is gone, instead of once there is no crafting table. */
	private static final class CraftingFaceMenu extends CraftingMenu {
		private final Level level;
		private final BlockPos pos;
		private final Direction side;
		private final StuckFace face;

		private CraftingFaceMenu(int id, Inventory inventory, Level level, BlockPos pos, Direction side, StuckFace face) {
			super(id, inventory, ContainerLevelAccess.create(level, pos));
			this.level = level;
			this.pos = pos;
			this.side = side;
			this.face = face;
		}

		@Override
		public boolean stillValid(Player user) {
			return Faces.getStuck(level, pos, side) == face && Compat.canReach(user, pos);
		}
	}
}
