package skindeep.blank;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.player.Player;

/** Makes iron golems attack anyone without a face, and pets attack an owner they no longer recognise. */
public class FacelessTargetGoal extends NearestAttackableTargetGoal<Player> {
	public FacelessTargetGoal(Mob mob) {
		super(mob, Player.class, true);
	}

	/**
	 * "Non-combat" skips two vanilla rules that would always spare the player: golems never attack players if one built
	 * them, and pets count their owner as an ally. The other combat rules are checked by canAttack.
	 */
	@Override
	protected void findTarget() {
		var conditions = TargetingConditions.forNonCombat().range(getFollowDistance()).selector((target/*? if >=26 {*//*, level*//*?}*/) -> turnsOn(target));
		target = ((ServerLevel) mob.level()).getNearestPlayer(conditions, mob, mob.getX(), mob.getEyeY(), mob.getZ());
	}

	/** Whether this mob would leave this player alone if it could see their face. */
	static boolean knows(Mob mob, Player player) {
		return mob instanceof IronGolem || mob instanceof TamableAnimal pet && pet.isTame() && pet.getOwner() == player;
	}

	private boolean turnsOn(LivingEntity target) {
		return target instanceof Player player && Faceless.is(player) && knows(mob, player) && mob.canAttack(player)
			&& !(mob instanceof TamableAnimal pet && pet.isOrderedToSit());
	}

	@Override
	public boolean canContinueToUse() {
		return mob.getTarget() != null && turnsOn(mob.getTarget()) && super.canContinueToUse();
	}
}
