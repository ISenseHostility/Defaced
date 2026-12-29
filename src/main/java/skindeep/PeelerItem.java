package skindeep;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Peels a face when empty, sticks it when loaded (see {@link FaceInteractions}). Sneak-use takes the face off the blade. */
public class PeelerItem extends Item {
	public PeelerItem(Properties properties) {
		super(properties);
	}

	/** The face on the blade as an item, from a block or a mob. Empty if there is none. */
	public static ItemStack heldFace(ItemStack peeler) {
		FaceType block = peeler.get(ModContent.HELD_FACE);
		if (block != null) {
			return ModContent.looseFace(block);
		}
		MobFace mob = peeler.get(ModContent.HELD_MOB_FACE);
		return mob == null ? ItemStack.EMPTY : ModContent.looseFace(mob);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack peeler = player.getItemInHand(hand);
		ItemStack held = heldFace(peeler);
		if (held.isEmpty() || !player.isSecondaryUseActive()) {
			return InteractionResultHolder.pass(peeler);
		}
		if (!level.isClientSide) {
			peeler.remove(ModContent.HELD_FACE);
			peeler.remove(ModContent.HELD_MOB_FACE);
			player.getInventory().placeItemBackInInventory(held);
		}
		return InteractionResultHolder.sidedSuccess(peeler, level.isClientSide);
	}

	@Override
	public Component getName(ItemStack stack) {
		ItemStack held = heldFace(stack);
		return held.isEmpty() ? super.getName(stack) : Component.translatable("item.skindeep.peeler.loaded", held.getHoverName());
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
		boolean block = stack.has(ModContent.HELD_FACE);
		boolean mob = stack.has(ModContent.HELD_MOB_FACE);
		hint(lines, block ? "stick" : mob ? "give_back" : "peel");
		if (block || mob) {
			hint(lines, "take_off");
		}
	}

	private static void hint(List<Component> lines, String key) {
		lines.add(Component.translatable("item.skindeep.peeler.hint." + key).withStyle(ChatFormatting.GRAY));
	}
}
