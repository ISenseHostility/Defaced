package skindeep.blank;

import com.mojang.authlib.GameProfile;
import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import skindeep.Compat;
import skindeep.ModContent;
import skindeep.ToolItem;

/** A player's stolen face. Whose it is and what it looks like are kept in the same way as for vanilla player heads. */
public class PlayerFaceItem extends ToolItem {
	private static final String OLD_KEY = "SkullOwner";

	public PlayerFaceItem(Properties properties) {
		super(properties);
	}

	public static ItemStack of(Player player) {
		ItemStack face = new ItemStack(ModContent.PLAYER_FACE);
		//? if >=26 {
		/*face.set(net.minecraft.core.component.DataComponents.PROFILE, net.minecraft.world.item.component.ResolvableProfile.createResolved(player.getGameProfile()));
		*///?} elif >=1.21 {
		face.set(net.minecraft.core.component.DataComponents.PROFILE, new net.minecraft.world.item.component.ResolvableProfile(player.getGameProfile()));
		//?} else {
		/*face.getOrCreateTag().put(OLD_KEY, net.minecraft.nbt.NbtUtils.writeGameProfile(new CompoundTag(), player.getGameProfile()));
		*///?}
		return face;
	}

	/** Whose face it is, or null if it is nobody's. */
	@Nullable
	public static GameProfile owner(ItemStack face) {
		//? if >=1.21 {
		var profile = face.get(net.minecraft.core.component.DataComponents.PROFILE);
		if (profile != null) {
			return /*? if >=26 {*//*profile.partialProfile()*//*?} else {*/profile.gameProfile()/*?}*/;
		}
		//?}
		CompoundTag data = Compat.oldData(face);
		if (data == null || !data.contains(OLD_KEY)) {
			return null;
		}
		//? if >=1.21 {
		// Made in an older version of the game. Good enough to give it back to its owner.
		CompoundTag old = Compat.compound(data, OLD_KEY);
		String name = /*? if >=26 {*//*old.getStringOr("Name", "")*//*?} else {*/old.getString("Name")/*?}*/;
		return !old.contains("Id") ? null
			: net.minecraft.core.UUIDUtil.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, old.get("Id")).result().map(id -> new GameProfile(id, name)).orElse(null);
		//?} else {
		/*return net.minecraft.nbt.NbtUtils.readGameProfile(data.getCompound(OLD_KEY));
		*///?}
	}

	public static boolean belongsTo(ItemStack face, Player player) {
		GameProfile owner = owner(face);
		return owner != null && player.getUUID().equals(Compat.id(owner));
	}

	@Override
	protected InteractionResult onUse(Level level, Player player, InteractionHand hand) {
		ItemStack face = player.getItemInHand(hand);
		if (!belongsTo(face, player) || !Faceless.is(player)) {
			if (!level.isClientSide()) {
				String why = Faceless.is(player) ? "message.skindeep.not_your_face" : "message.skindeep.you_have_a_face";
				Compat.tell(player, Component.translatable(why));
			}
			return InteractionResult.FAIL;
		}
		if (player instanceof ServerPlayer owner) {
			Faceless.restore(owner);
			face.shrink(1);
		}
		return Compat.success(level);
	}

	@Override
	public Component getName(ItemStack stack) {
		GameProfile owner = owner(stack);
		return owner == null || Compat.name(owner).isEmpty() ? super.getName(stack) : Component.translatable("item.skindeep.player_face.named", Compat.name(owner));
	}

	@Override
	protected void hints(ItemStack stack, Consumer<String> hints) {
		hints.accept("player_face.hint");
	}
}
