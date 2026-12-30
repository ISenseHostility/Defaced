//? if neoforge {
/*package defaced.loader.neoforge;

import com.mojang.serialization.MapCodec;
import defaced.ModContent;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.ModifiableBiomeInfo;

/^* The Blank is rare, and lives wherever zombies do. Zombies have a weight of 95 and endermen 10. ^/
public record BesideZombies() implements BiomeModifier {
	public static final MapCodec<BesideZombies> CODEC = MapCodec.unit(new BesideZombies());

	@Override
	//? if >=26.4 {
	public void modify(net.minecraft.core.RegistryAccess registries, Holder<Biome> biome, Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {
	//?} else {
	public void modify(Holder<Biome> biome, Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {
	//?}
		if (phase != Phase.ADD) {
			return;
		}
		var spawns = builder.getMobSpawnSettings();
		//? if >=26.4 {
		// There is no list at all for places where no monsters live.
		var monsters = spawns.getSpawner(MobCategory.MONSTER);
		if (monsters != null && monsters.build().unwrap().stream().anyMatch(spawn -> spawn.value().type() == EntityType.ZOMBIE)) {
			spawns.addSpawn(ModContent.THE_BLANK, 10, new net.minecraft.util.valueproviders.ConstantInt(1));
		}
		//?} elif >=26 {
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
	public MapCodec<? extends BiomeModifier> codec() {
		return CODEC;
	}
}
*///?}
