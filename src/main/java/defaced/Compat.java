package defaced;

import com.mojang.authlib.GameProfile;
import com.mojang.datafixers.DSL;
import com.mojang.serialization.Dynamic;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** The same small things, said the way each version of the game wants to hear them. */
public final class Compat {
	/** The save format of 1.21.1, the only version of the game that this mod was for up to 0.5.0. */
	private static final int OLDEST = 3955;

	public static final SoundEvent PEEL_SOUND = SoundEvents.AXE_STRIP/*? if >=26.4 {*//*.value()*//*?}*/;
	public static final SoundEvent STICK_SOUND =
		//? if >=26.4 {
		/*SoundEvents.SLIME_BLOCK.placeSound().orElseThrow().value();
		*///?} else {
		SoundEvents.SLIME_BLOCK_PLACE;
		//?}

	private Compat() {
	}

	/** An empty one if there is none. */
	public static CompoundTag compound(CompoundTag tag, String key) {
		//? if >=26 {
		/*return tag.getCompoundOrEmpty(key);
		*///?} else {
		return tag.getCompound(key);
		//?}
	}

	/** 0 if there is none. */
	public static int integer(CompoundTag tag, String key) {
		//? if >=26 {
		/*return tag.getIntOr(key, 0);
		*///?} else {
		return tag.getInt(key);
		//?}
	}

	public static java.util.UUID id(GameProfile profile) {
		return profile./*? if >=26 {*//*id*//*?} else {*/getId/*?}*/();
	}

	public static String name(GameProfile profile) {
		return profile./*? if >=26 {*//*name*//*?} else {*/getName/*?}*/();
	}

	/** Whether this is a full block that lets no light through. */
	public static boolean isSolid(BlockState state) {
		//? if >=26 {
		/*return state.isSolidRender();
		*///?} else {
		return state.isSolidRender(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
		//?}
	}

	public static ChunkPos chunkAt(BlockPos pos) {
		//? if >=26 {
		/*return ChunkPos.containing(pos);
		*///?} else {
		return new ChunkPos(pos);
		//?}
	}

	//? if >=1.21 {
	/** Sends one of these as its number. */
	static <E extends Enum<E>> net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, E> byId(E[] values) {
		return net.minecraft.network.codec.ByteBufCodecs.idMapper(
			net.minecraft.util.ByIdMap.continuous(E::ordinal, values, net.minecraft.util.ByIdMap.OutOfBoundsStrategy.ZERO), E::ordinal);
	}
	//?}

	/**
	 * An item's own data as the oldest versions of the game keep it, or null if it has none. Newer versions still have it for
	 * items that were made in an older one. Do not modify.
	 */
	@Nullable
	public static CompoundTag oldData(ItemStack stack) {
		//? if >=1.21 {
		var data = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
		return data == null ? null : data.copyTag();
		//?} else {
		/*return stack.getTag();
		*///?}
	}

	/** Whether a screen that belongs to this block may stay open. */
	public static boolean canReach(Player player, BlockPos pos) {
		//? if >=26 {
		/*return player.isWithinBlockInteractionRange(pos, 4.0);
		*///?} elif >=1.21 {
		return player.canInteractWithBlock(pos, 4.0);
		//?} else {
		/*return player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64;
		*///?}
	}

	/** For something that worked, and that the player should be seen doing. */
	public static InteractionResult success(Level level) {
		//? if >=26 {
		/*return InteractionResult.SUCCESS;
		*///?} else {
		return InteractionResult.sidedSuccess(level.isClientSide());
		//?}
	}

	/** Shows a line above the player's hotbar. */
	public static void tell(Player player, Component message) {
		//? if >=26 {
		/*player.sendOverlayMessage(message);
		*///?} else {
		player.displayClientMessage(message, true);
		//?}
	}

	/** Uses one up, unless the player is in creative mode. Returns what was used. */
	public static ItemStack useOne(ItemStack stack, Player player) {
		//? if >=1.21 {
		return stack.consumeAndReturn(1, player);
		//?} else {
		/*ItemStack one = stack.copyWithCount(1);
		if (!player.getAbilities().instabuild) {
			stack.shrink(1);
		}
		return one;
		*///?}
	}

	/** Puts something in the player's inventory, or on the ground if that is full. Only for the server. */
	public static void give(Player player, ItemStack stack) {
		player.getInventory().placeItemBackInInventory(stack/*? if >=26.4 {*//*, net.minecraft.util.Prediction.SERVER_ONLY*//*?}*/);
	}

	public static void markUnsaved(ServerLevel level, BlockPos pos) {
		//? if >=26 {
		/*level.getChunkAt(pos).markUnsaved();
		*///?} else {
		level.getChunkAt(pos).setUnsaved(true);
		//?}
	}

	/** The game's number for its save format. It is saved along with anything that {@link #upgradeContents} may be needed for. */
	public static int dataVersion() {
		//? if >=26 {
		/*return SharedConstants.getCurrentVersion().dataVersion().version();
		*///?} else {
		return SharedConstants.getCurrentVersion().getDataVersion().getVersion();
		//?}
	}

	/**
	 * Brings the insides of a furnace or barrel up to date after the world has moved to a newer version of the game. The
	 * game does that itself for its own blocks, but it doesn't know that there are items in here.
	 *
	 * @param from the save format they are in, or 0 if nobody wrote it down, which only 0.5.0 and older didn't
	 */
	public static CompoundTag upgradeContents(CompoundTag contents, String block, int from) {
		return contents.isEmpty() ? contents : upgrade(contents, References.BLOCK_ENTITY, block, from == 0 ? OLDEST : from);
	}

	/** Does the same for a block, as the game writes down which one it is and which way it faces. */
	public static CompoundTag upgradeState(CompoundTag state, int from) {
		return state.isEmpty() ? state : update(state, References.BLOCK_STATE, from == 0 ? OLDEST : from);
	}

	/** Does the same for one of this mod's mobs and what it is wearing. The game treats it as if it were a zombie. */
	public static CompoundTag upgradeMob(CompoundTag mob, int from) {
		// Without a version, it is from 0.5.0 or a command. What mobs wear had another name back then.
		int since = from == 0 && mob.contains("ArmorItems") ? OLDEST : from;
		return since == 0 ? mob : upgrade(mob, References.ENTITY, "minecraft:zombie", since);
	}

	private static CompoundTag upgrade(CompoundTag saved, DSL.TypeReference type, String as, int from) {
		CompoundTag named = saved.copy();
		named.putString("id", as);
		return from >= dataVersion() ? saved : update(named, type, from);
	}

	private static CompoundTag update(CompoundTag saved, DSL.TypeReference type, int from) {
		if (from >= dataVersion()) {
			return saved;
		}
		Tag upgraded = DataFixers.getDataFixer().update(type, new Dynamic<Tag>(NbtOps.INSTANCE, saved), from, dataVersion()).getValue();
		return upgraded instanceof CompoundTag done ? done : saved;
	}

	/** Gives a block entity back what {@code saveWithoutMetadata} got out of it. */
	public static void load(BlockEntity entity, CompoundTag saved, Level level) {
		//? if >=26 {
		/*entity.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), saved));
		*///?} elif >=1.21 {
		entity.loadWithComponents(saved, level.registryAccess());
		//?} else {
		/*entity.load(saved);
		*///?}
	}

	public static CompoundTag saveItems(NonNullList<ItemStack> items, Level level) {
		//? if >=26 {
		/*var output = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess());
		ContainerHelper.saveAllItems(output, items);
		return output.buildResult();
		*///?} elif >=1.21 {
		return ContainerHelper.saveAllItems(new CompoundTag(), items, level.registryAccess());
		//?} else {
		/*return ContainerHelper.saveAllItems(new CompoundTag(), items);
		*///?}
	}

	public static void loadItems(CompoundTag saved, NonNullList<ItemStack> items, Level level) {
		//? if >=26 {
		/*ContainerHelper.loadAllItems(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), saved), items);
		*///?} elif >=1.21 {
		ContainerHelper.loadAllItems(saved, items, level.registryAccess());
		//?} else {
		/*ContainerHelper.loadAllItems(saved, items);
		*///?}
	}
}
