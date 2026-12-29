package skindeep.blank;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import skindeep.Compat;
import skindeep.MobFaceItem;

/**
 * A mob with no face that wants yours. It takes one by touching you, puts it on and runs. The face is worn as a head item,
 * so saving it and showing it to players is left to vanilla.
 */
public class TheBlank extends Monster {
	/** Only on solid ground. */
	//? if >=1.21 {
	public static final net.minecraft.world.entity.SpawnPlacementType PLACEMENT = net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND;
	//?} else {
	/*public static final net.minecraft.world.entity.SpawnPlacements.Type PLACEMENT = net.minecraft.world.entity.SpawnPlacements.Type.ON_GROUND;
	*///?}
	/** How long the outline of a fleeing thief shows through walls. */
	private static final int GLOW_TICKS = 20 * 20;
	/** How long one that has had its face peeled off waits before trying again. */
	private static final int SULK_TICKS = 6 * 20;

	private static final String VERSION_KEY = "skindeep:data_version";

	private int sulking;

	public TheBlank(EntityType<? extends TheBlank> type, Level level) {
		super(type, level);
		// Vanilla only drops equipment some of the time. See dropEquipment.
		setDropChance(EquipmentSlot.HEAD, 0);
	}

	public static AttributeSupplier.Builder attributes() {
		// Fleeing at 1.1 times this is about as fast as a walking player, so sprinting catches it.
		return createMonsterAttributes().add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.ATTACK_DAMAGE, 2).add(Attributes.FOLLOW_RANGE, 32);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Player.class, player -> hasFace(), 16, 1.0, 1.1, EntitySelector.NO_CREATIVE_OR_SPECTATOR::test));
		goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, false));
		goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
		goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12));
		goalSelector.addGoal(7, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this));
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, (target/*? if >=26 {*//*, level*//*?}*/) -> wants((Player) target)));
	}

	// ---- wanting and taking faces ----

	public ItemStack face() {
		return getItemBySlot(EquipmentSlot.HEAD);
	}

	public boolean hasFace() {
		return !face().isEmpty();
	}

	private static boolean wearsMobFace(Player player) {
		return player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof MobFaceItem;
	}

	/** Whether there is a face to be had from this player: one they are wearing, or their own. */
	public boolean wants(Player player) {
		return !hasFace() && sulking == 0 && (wearsMobFace(player) || !Faceless.is(player));
	}

	/** Takes whichever face is on top, so wearing a mob's face protects your own once. */
	private void takeFace(ServerPlayer player) {
		if (hasFace()) {
			return;
		}
		if (wearsMobFace(player)) {
			ItemStack worn = player.getItemBySlot(EquipmentSlot.HEAD).copyAndClear();
			Compat.tell(player, Component.translatable("message.skindeep.lost_mask", worn.getHoverName()));
			putOn(worn);
		} else if (!Faceless.is(player)) {
			Faceless.loseFace(player);
			Compat.tell(player, Component.translatable("message.skindeep.lost_face"));
			putOn(PlayerFaceItem.of(player));
			addEffect(new MobEffectInstance(MobEffects.GLOWING, GLOW_TICKS));
		}
	}

	/** Puts a face on this Blank, which is then happy and keeps away from everyone. */
	public void putOn(ItemStack face) {
		setItemSlot(EquipmentSlot.HEAD, face);
		setTarget(null);
		playSound(SoundEvents.AXE_STRIP);
	}

	/** Pulls the face off again. */
	public ItemStack peel() {
		ItemStack face = face().copyAndClear();
		sulking = SULK_TICKS;
		setTarget(null);
		playSound(SoundEvents.AXE_STRIP);
		return face;
	}

	@Override
	public boolean doHurtTarget(/*? if >=26 {*//*ServerLevel level, *//*?}*/Entity target) {
		boolean touched = super.doHurtTarget(/*? if >=26 {*//*level, *//*?}*/target);
		if (touched && target instanceof ServerPlayer player && player.isAlive()) {
			takeFace(player);
		}
		return touched;
	}

	/** One that has a face has nothing left to fight for, whatever its goals say. */
	@Override
	public void setTarget(@Nullable LivingEntity target) {
		super.setTarget(hasFace() ? null : target);
	}

	@Override
	protected void customServerAiStep(/*? if >=26 {*//*ServerLevel level*//*?}*/) {
		super.customServerAiStep(/*? if >=26 {*//*level*//*?}*/);
		if (sulking > 0) {
			sulking--;
		}
	}

	// ---- never losing a stolen face ----

	//? if >=26 {
	/*@Override
	public void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput data) {
		super.addAdditionalSaveData(data);
		data.putInt(VERSION_KEY, Compat.dataVersion());
	}

	@Override
	public void load(net.minecraft.world.level.storage.ValueInput data) {
		super.load(data.read(com.mojang.serialization.MapCodec.assumeMapUnsafe(net.minecraft.nbt.CompoundTag.CODEC))
			.map(saved -> net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, registryAccess(),
				Compat.upgradeMob(saved, data.getIntOr(VERSION_KEY, 0)))).orElse(data));
	}
	*///?} else {
	@Override
	public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag data) {
		super.addAdditionalSaveData(data);
		data.putInt(VERSION_KEY, Compat.dataVersion());
	}

	@Override
	public void load(net.minecraft.nbt.CompoundTag data) {
		super.load(Compat.upgradeMob(data, data.getInt(VERSION_KEY)));
	}
	//?}

	@Override
	public boolean requiresCustomPersistence() {
		return hasFace() || super.requiresCustomPersistence();
	}

	@Override
	public void checkDespawn() {
		if (level().getDifficulty() == Difficulty.PEACEFUL && level() instanceof ServerLevel level) {
			dropFace(level);
		}
		super.checkDespawn();
	}

	/** Runs whether or not mobs are allowed to drop loot. */
	@Override
	//? if >=26 {
	/*protected void dropEquipment(ServerLevel level) {
		super.dropEquipment(level);
	*///?} else {
	protected void dropEquipment() {
		super.dropEquipment();
	//?}
		if (level() instanceof ServerLevel here) {
			dropFace(here);
		}
	}

	private void dropFace(ServerLevel level) {
		if (hasFace()) {
			ItemEntity dropped = spawnAtLocation(/*? if >=26 {*//*level, *//*?}*/face().copyAndClear());
			if (dropped != null) {
				dropped.setUnlimitedLifetime();
			}
		}
	}

	// ---- it makes no noise until you hurt it, and then it sounds like a person ----

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.PLAYER_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.PLAYER_DEATH;
	}
}
