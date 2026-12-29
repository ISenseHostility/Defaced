package skindeep.blank;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.Level;
import skindeep.ModContent;

/** A player's stolen face. Whose it is and what it looks like are kept in the same component as vanilla player heads. */
public class PlayerFaceItem extends Item {
	public PlayerFaceItem(Properties properties) {
		super(properties);
	}

	public static ItemStack of(Player player) {
		ItemStack face = new ItemStack(ModContent.PLAYER_FACE);
		face.set(DataComponents.PROFILE, new ResolvableProfile(player.getGameProfile()));
		return face;
	}

	public static boolean belongsTo(ItemStack face, Player player) {
		ResolvableProfile owner = face.get(DataComponents.PROFILE);
		return owner != null && owner.id().filter(player.getUUID()::equals).isPresent();
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack face = player.getItemInHand(hand);
		if (!belongsTo(face, player) || !Faceless.is(player)) {
			if (!level.isClientSide) {
				String why = Faceless.is(player) ? "message.skindeep.not_your_face" : "message.skindeep.you_have_a_face";
				player.displayClientMessage(Component.translatable(why), true);
			}
			return InteractionResultHolder.fail(face);
		}
		if (player instanceof ServerPlayer owner) {
			Faceless.restore(owner);
			face.shrink(1);
		}
		return InteractionResultHolder.sidedSuccess(face, level.isClientSide);
	}

	@Override
	public Component getName(ItemStack stack) {
		ResolvableProfile owner = stack.get(DataComponents.PROFILE);
		return owner == null || owner.name().isEmpty() ? super.getName(stack) : Component.translatable("item.skindeep.player_face.named", owner.name().get());
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
		lines.add(Component.translatable("item.skindeep.player_face.hint").withStyle(ChatFormatting.GRAY));
	}
}
