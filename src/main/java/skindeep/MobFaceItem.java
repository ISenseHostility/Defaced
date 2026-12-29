package skindeep;

import java.util.function.Consumer;
import net.minecraft.world.item.ItemStack;

/** A mob's face, worn like a mask. See {@link MobFaces#cannotSee}. */
public class MobFaceItem extends ToolItem
	//? if <26
	implements net.minecraft.world.item.Equipable
{
	private final MobFace face;

	public MobFaceItem(MobFace face, Properties properties) {
		super(properties);
		this.face = face;
	}

	public MobFace face() {
		return face;
	}

	//? if <26 {
	@Override
	public net.minecraft.world.entity.EquipmentSlot getEquipmentSlot() {
		return net.minecraft.world.entity.EquipmentSlot.HEAD;
	}

	@Override
	public net.minecraft.world.InteractionResultHolder<ItemStack> use(net.minecraft.world.level.Level level, net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
		return swapWithEquipmentSlot(this, level, player, hand);
	}
	//?}

	@Override
	protected void hints(ItemStack stack, Consumer<String> hints) {
		hints.accept("mob_face.hint");
	}
}
