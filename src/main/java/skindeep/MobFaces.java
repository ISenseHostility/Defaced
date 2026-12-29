package skindeep;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.jetbrains.annotations.Nullable;

/** The same rule for mobs: a mob without its face can't see, and a face works on whoever wears it. */
public final class MobFaces {
	private MobFaces() {
	}

	/** The face this mob has lost, or null if it still has it. Known to clients too. */
	@Nullable
	public static MobFace lost(LivingEntity mob) {
		return mob.getAttached(ModContent.LOST_FACE);
	}

	/** Peels a mob's face off, leaving it blind. Null if it has none, or none that comes off. */
	@Nullable
	public static MobFace peel(Mob mob) {
		MobFace face = MobFace.of(mob.getType());
		if (face == null || lost(mob) != null) {
			return null;
		}
		mob.setAttached(ModContent.LOST_FACE, face);
		mob.setTarget(null);
		mob.setLastHurtByMob(null);
		play(mob, SoundEvents.AXE_STRIP);
		return face;
	}

	/** Gives a mob the face it lost. */
	public static boolean giveBack(Mob mob, MobFace face) {
		if (lost(mob) != face) {
			return false;
		}
		mob.removeAttached(ModContent.LOST_FACE);
		play(mob, SoundEvents.SLIME_BLOCK_PLACE);
		return true;
	}

	/**
	 * Whether this mob fails to notice the target. Faceless mobs notice nobody. Mobs of the same kind as a worn face
	 * don't notice the wearer, except one the wearer has just hit: vanilla forgets that after five seconds.
	 */
	public static boolean cannotSee(LivingEntity mob, LivingEntity target) {
		if (lost(mob) != null) {
			return true;
		}
		return target.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof MobFaceItem worn
			&& worn.face().fools(mob.getType()) && mob.getLastHurtByMob() != target;
	}

	private static void play(Mob mob, SoundEvent sound) {
		mob.level().playSound(null, mob.blockPosition(), sound, mob.getSoundSource(), 1.0F, 1.0F);
	}
}
