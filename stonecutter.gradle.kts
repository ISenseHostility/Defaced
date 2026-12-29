plugins {
	id("dev.kikugie.stonecutter")
	id("net.fabricmc.fabric-loom") version "1.20.2" apply false
	id("net.fabricmc.fabric-loom-remap") version "1.20.2" apply false
	id("net.neoforged.moddev") version "2.0.152" apply false
	id("net.neoforged.moddev.legacyforge") version "2.0.152" apply false
	id("net.minecraftforge.gradle") version "7.0.42" apply false
	id("net.minecraftforge.jarjar") version "0.2.3" apply false
}

stonecutter active "1.21.1-fabric"

stonecutter parameters {
	constants.match(current.project.substringAfterLast('-'), "fabric", "forge", "neoforge")
	// There is no Sodium for newer versions of Forge. On 1.20.1 it goes by the name of Embeddium.
	constants["sodium"] = !current.project.endsWith("-forge") || current.version == "1.20.1"
	// Things that are only called something else in newer versions.
	replacements.string(current.parsed >= "26") {
		replace("ResourceLocation", "Identifier")
		replace("GuiGraphics", "GuiGraphicsExtractor")
		replace("RenderChunkRegion", "RenderSectionRegion")
		replace("world.level.BlockAndTintGetter", "client.renderer.block.BlockAndTintGetter")
		replace("net.minecraft.client.renderer.RenderType", "net.minecraft.client.renderer.rendertype.RenderType")
		replace("world.entity.animal.IronGolem", "world.entity.animal.golem.IronGolem")
		replace("world.entity.animal.Wolf", "world.entity.animal.wolf.Wolf")
		replace("world.entity.animal.Cat", "world.entity.animal.feline.Cat")
	}
	// Sodium up to 0.5, and Embeddium.
	replacements.string(current.parsed < "1.21") {
		replace("net.caffeinemc.mods.sodium", "me.jellysquid.mods.sodium")
		replace("net/caffeinemc/mods/sodium", "me/jellysquid/mods/sodium")
		replace("LevelSlice", "WorldSlice")
	}
}
