package defaced.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import defaced.Compat;
import defaced.FaceOwner;
import defaced.Faces;
import defaced.MobFace;
import defaced.MobFaces;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public class LivingEntityMixin implements FaceOwner {
	@Unique
	private static final String DEFACED$LOST = "defaced:lost_face", DEFACED$FACELESS = "defaced:faceless";
	@Unique
	@Nullable
	private MobFace defaced$lost;
	@Unique
	private boolean defaced$faceless;

	@Override
	@Nullable
	public MobFace defaced$lostFace() {
		return defaced$lost;
	}

	@Override
	public boolean defaced$isFaceless() {
		return defaced$faceless;
	}

	@Override
	public void defaced$set(@Nullable MobFace lost, boolean faceless) {
		defaced$lost = lost;
		defaced$faceless = faceless;
	}

	//? if >=26 {
	/*@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void defaced$save(net.minecraft.world.level.storage.ValueOutput data, CallbackInfo ci) {
		data.storeNullable(DEFACED$LOST, MobFace.CODEC, defaced$lost);
		if (defaced$faceless) {
			data.putBoolean(DEFACED$FACELESS, true);
		}
	}

	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
	private void defaced$load(net.minecraft.world.level.storage.ValueInput data, CallbackInfo ci) {
		var old = data.childOrEmpty("fabric:attachments");
		defaced$lost = data.read(DEFACED$LOST, MobFace.CODEC).or(() -> old.read(DEFACED$LOST, MobFace.CODEC)).orElse(null);
		defaced$faceless = data.getBooleanOr(DEFACED$FACELESS, false) || old.getBooleanOr(DEFACED$FACELESS, false);
	}
	*///?} else {
	@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void defaced$save(CompoundTag data, CallbackInfo ci) {
		if (defaced$lost != null) {
			data.putString(DEFACED$LOST, defaced$lost.getSerializedName());
		}
		if (defaced$faceless) {
			data.putBoolean(DEFACED$FACELESS, true);
		}
	}

	/** Up to 0.5.0 there was only a version for Fabric, which kept these with other mods' data. */
	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
	private void defaced$load(CompoundTag data, CallbackInfo ci) {
		CompoundTag old = Compat.compound(data, "fabric:attachments");
		CompoundTag from = data.contains(DEFACED$LOST) ? data : old;
		defaced$lost = from.contains(DEFACED$LOST) ? MobFace.CODEC.parse(NbtOps.INSTANCE, from.get(DEFACED$LOST)).result().orElse(null) : null;
		defaced$faceless = data.getBoolean(DEFACED$FACELESS) || old.getBoolean(DEFACED$FACELESS);
	}
	//?}

	/** Sliding on ice faces, for players and mobs. See {@link EntityMixin}. */
	@WrapOperation(
		method = /*? if >=26 {*//*"travelInAir"*//*?} else {*/"travel"/*?}*/,
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;")
	)
	private BlockState defaced$standOnFace(Level level, BlockPos pos, Operation<BlockState> original) {
		return Faces.floor(level, pos, original.call(level, pos));
	}

	/** Stops fooled mobs from picking someone as a target. */
	@ModifyReturnValue(method = "canAttack(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("RETURN"))
	private boolean defaced$cannotSee(boolean canAttack, LivingEntity target) {
		return canAttack && !MobFaces.cannotSee((LivingEntity) (Object) this, target);
	}
}
