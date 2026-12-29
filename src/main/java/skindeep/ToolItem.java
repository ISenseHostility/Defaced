package skindeep;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** An item that does something when used in the air and explains itself, in whatever way this version of the game asks for it. */
public abstract class ToolItem extends Item {
	protected ToolItem(Properties properties) {
		super(properties);
	}

	/** Null leaves it to the game. */
	@Nullable
	protected InteractionResult onUse(Level level, Player player, InteractionHand hand) {
		return null;
	}

	/** Adds the names of hints, which are translated and put below the item's name. */
	protected abstract void hints(ItemStack stack, Consumer<String> hints);

	private static Component hint(String key) {
		return Component.translatable("item.skindeep." + key).withStyle(ChatFormatting.GRAY);
	}

	//? if >=26 {
	/*@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		InteractionResult result = onUse(level, player, hand);
		return result == null ? super.use(level, player, hand) : result;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		hints(stack, key -> lines.accept(hint(key)));
	}
	*///?} else {
	@Override
	public net.minecraft.world.InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		InteractionResult result = onUse(level, player, hand);
		return result == null ? super.use(level, player, hand) : new net.minecraft.world.InteractionResultHolder<>(result, player.getItemInHand(hand));
	}

	@Override
	public void appendHoverText(ItemStack stack, /*? if >=1.21 {*/TooltipContext context/*?} else {*//*@Nullable Level level*//*?}*/, List<Component> lines, TooltipFlag flag) {
		hints(stack, key -> lines.add(hint(key)));
	}
	//?}
}
