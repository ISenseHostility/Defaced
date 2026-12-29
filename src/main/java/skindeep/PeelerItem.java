package skindeep;

import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Peels a face when empty, sticks it when loaded (see {@link FaceInteractions}). Sneak-use takes the face off the blade. */
public class PeelerItem extends ToolItem {
	public PeelerItem(Properties properties) {
		super(properties);
	}

	@Override
	protected InteractionResult onUse(Level level, Player player, InteractionHand hand) {
		ItemStack peeler = player.getItemInHand(hand);
		ItemStack held = HeldFace.asItem(peeler);
		if (held.isEmpty() || !player.isSecondaryUseActive()) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide()) {
			HeldFace.clear(peeler);
			player.getInventory().placeItemBackInInventory(held);
		}
		return Compat.success(level);
	}

	//? if >=26 {
	/*@Override
	public void inventoryTick(ItemStack stack, net.minecraft.server.level.ServerLevel level, net.minecraft.world.entity.Entity owner, @org.jetbrains.annotations.Nullable net.minecraft.world.entity.EquipmentSlot slot) {
		HeldFace.bringUpToDate(stack);
	}
	*///?} elif >=1.21 {
	@Override
	public void inventoryTick(ItemStack stack, Level level, net.minecraft.world.entity.Entity owner, int slot, boolean selected) {
		if (!level.isClientSide()) {
			HeldFace.bringUpToDate(stack);
		}
	}
	//?}

	@Override
	public Component getName(ItemStack stack) {
		ItemStack held = HeldFace.asItem(stack);
		return held.isEmpty() ? super.getName(stack) : Component.translatable("item.skindeep.peeler.loaded", held.getHoverName());
	}

	@Override
	protected void hints(ItemStack stack, Consumer<String> hints) {
		boolean block = HeldFace.block(stack) != null;
		boolean mob = HeldFace.mob(stack) != null;
		hints.accept(block ? "peeler.hint.stick" : mob ? "peeler.hint.give_back" : "peeler.hint.peel");
		if (block || mob) {
			hints.accept("peeler.hint.take_off");
		}
	}
}
