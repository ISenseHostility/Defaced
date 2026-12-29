//? if forge || neoforge {
/*package skindeep.loader;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
//? if neoforge {
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.ModifiableBiomeInfo;
//?} else {
import net.minecraftforge.common.world.BiomeModifier;
import net.minecraftforge.common.world.ModifiableBiomeInfo;
//?}
import skindeep.ModContent;

/^* The Blank is rare, and lives wherever zombies do. Zombies have a weight of 95 and endermen 10. ^/
public record BesideZombies() implements BiomeModifier {
	//? if >=1.21 {
	public static final com.mojang.serialization.MapCodec<BesideZombies> CODEC = com.mojang.serialization.MapCodec.unit(new BesideZombies());
	//?} else {
	public static final com.mojang.serialization.Codec<BesideZombies> CODEC = com.mojang.serialization.Codec.unit(new BesideZombies());
	//?}

	@Override
	public void modify(Holder<Biome> biome, Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {
		if (phase != Phase.ADD) {
			return;
		}
		var spawns = builder.getMobSpawnSettings();
		//? if >=26 {
		if (spawns.getSpawner(MobCategory.MONSTER).build().unwrap().stream().anyMatch(spawn -> spawn.value().type() == EntityType.ZOMBIE)) {
			spawns.addSpawn(MobCategory.MONSTER, 10, new MobSpawnSettings.SpawnerData(ModContent.THE_BLANK, 1, 1));
		}
		//?} else {
		if (spawns.getSpawner(MobCategory.MONSTER).stream().anyMatch(spawn -> spawn.type == EntityType.ZOMBIE)) {
			spawns.addSpawn(MobCategory.MONSTER, new MobSpawnSettings.SpawnerData(ModContent.THE_BLANK, 10, 1, 1));
		}
		//?}
	}

	@Override
	//? if >=1.21 {
	public com.mojang.serialization.MapCodec<? extends BiomeModifier> codec() {
	//?} else {
	public com.mojang.serialization.Codec<? extends BiomeModifier> codec() {
	//?}
		return CODEC;
	}
}
*///?}
