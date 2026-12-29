package skindeep;

import net.minecraft.world.item.Item;

/** A loose face, dropped when the block it was stuck to goes away. It can be stuck straight back on something. */
public class FaceItem extends Item {
	private final FaceType type;

	public FaceItem(FaceType type, Properties properties) {
		super(properties);
		this.type = type;
	}

	public FaceType type() {
		return type;
	}
}
