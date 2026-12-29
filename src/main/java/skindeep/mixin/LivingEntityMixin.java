package skindeep.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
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
import skindeep.Compat;
import skindeep.FaceOwner;
import skindeep.Faces;
import skindeep.MobFace;
import skindeep.MobFaces;

@Mixin(LivingEntity.class)
public class LivingEntityMixin implements FaceOwner {
	@Unique
	private static final String SKINDEEP$LOST = "skindeep:lost_face", SKINDEEP$FACELESS = "skindeep:faceless";
	@Unique
	@Nullable
	private MobFace skindeep$lost;
	@Unique
	private boolean skindeep$faceless;

	@Override
	@Nullable
	public MobFace skindeep$lostFace() {
		return skindeep$lost;
	}

	@Override
	public boolean skindeep$isFaceless() {
		return skindeep$faceless;
	}

	@Override
	public void skindeep$set(@Nullable MobFace lost, boolean faceless) {
		skindeep$lost = lost;
		skindeep$faceless = faceless;
	}

	//? if >=26 {
	/*@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void skindeep$save(net.minecraft.world.level.storage.ValueOutput data, CallbackInfo ci) {
		data.storeNullable(SKINDEEP$LOST, MobFace.CODEC, skindeep$lost);
		if (skindeep$faceless) {
			data.putBoolean(SKINDEEP$FACELESS, true);
		}
	}

	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
	private void skindeep$load(net.minecraft.world.level.storage.ValueInput data, CallbackInfo ci) {
		var old = data.childOrEmpty("fabric:attachments");
		skindeep$lost = data.read(SKINDEEP$LOST, MobFace.CODEC).or(() -> old.read(SKINDEEP$LOST, MobFace.CODEC)).orElse(null);
		skindeep$faceless = data.getBooleanOr(SKINDEEP$FACELESS, false) || old.getBooleanOr(SKINDEEP$FACELESS, false);
	}
	*///?} else {
	@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void skindeep$save(CompoundTag data, CallbackInfo ci) {
		if (skindeep$lost != null) {
			data.putString(SKINDEEP$LOST, skindeep$lost.getSerializedName());
		}
		if (skindeep$faceless) {
			data.putBoolean(SKINDEEP$FACELESS, true);
		}
	}

	/** Up to 0.5.0 there was only a version for Fabric, which kept these with other mods' data. */
	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
	private void skindeep$load(CompoundTag data, CallbackInfo ci) {
		CompoundTag old = Compat.compound(data, "fabric:attachments");
		CompoundTag from = data.contains(SKINDEEP$LOST) ? data : old;
		skindeep$lost = from.contains(SKINDEEP$LOST) ? MobFace.CODEC.parse(NbtOps.INSTANCE, from.get(SKINDEEP$LOST)).result().orElse(null) : null;
		skindeep$faceless = data.getBoolean(SKINDEEP$FACELESS) || old.getBoolean(SKINDEEP$FACELESS);
	}
	//?}

	/** Sliding on ice faces, for players and mobs. See {@link EntityMixin}. */
	@WrapOperation(
		method = /*? if >=26 {*//*"travelInAir"*//*?} else {*/"travel"/*?}*/,
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;")
	)
	private BlockState skindeep$standOnFace(Level level, BlockPos pos, Operation<BlockState> original) {
		return Faces.floor(level, pos, original.call(level, pos));
	}

	/** Stops fooled mobs from picking someone as a target. */
	@ModifyReturnValue(method = "canAttack(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("RETURN"))
	private boolean skindeep$cannotSee(boolean canAttack, LivingEntity target) {
		return canAttack && !MobFaces.cannotSee((LivingEntity) (Object) this, target);
	}
}
