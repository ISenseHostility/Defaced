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
		replace("world.entity.animal.Pig", "world.entity.animal.pig.Pig")
		replace("world.entity.monster.Zombie", "world.entity.monster.zombie.Zombie")
		replace("world.entity.monster.Drowned", "world.entity.monster.zombie.Drowned")
		replace("world.entity.vehicle.Boat", "world.entity.vehicle.boat.AbstractBoat")
		replace("world.entity.projectile.Arrow", "world.entity.projectile.arrow.Arrow")
		replace("MobEffects.DAMAGE_RESISTANCE", "MobEffects.RESISTANCE")
		replace("ClickType", "ContainerInput")
		replace("handleInventoryMouseClick", "handleContainerInput")
	}
	replacements.string(current.parsed >= "26.4") {
		replace("net.minecraft.client.renderer.LevelRenderer", "net.minecraft.util.LightCoordsUtil")
		replace("net/minecraft/client/renderer/LevelRenderer", "net/minecraft/util/LightCoordsUtil")
		replace("LevelRenderer.getLightCoords", "LightCoordsUtil.getLightCoords")
		replace("LevelRenderer.BrightnessGetter", "LightCoordsUtil.BrightnessGetter")
		replace("net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED", "net.minecraft.client.gui.GuiPipeline.TEXTURED")
		replace("SpawnerData(ModContent.THE_BLANK, 1, 1)", "SpawnerData(ModContent.THE_BLANK, new net.minecraft.util.valueproviders.ConstantInt(1))")
		replace("net.minecraft.world.level.block.SoundType", "net.minecraft.world.level.block.sounds.BlockSoundSets")
		replace("SoundType.PACKED_MUD", "BlockSoundSets.PACKED_MUD")
		replace("net.minecraft.world.entity.monster.Slime", "net.minecraft.world.entity.monster.cubemob.Slime")
		replace("RedStoneWireBlock", "RedstoneWireBlock")
		// Only in the tests.
		replace("net.minecraft.advancements.CriteriaTriggers", "net.minecraft.advancements.triggers.CriteriaTriggers")
		replace(".setInvulnerable(", ".setPermanentlyInvulnerable(")
		replace("client.screen", "client.gui.screen()")
		replace("client.setScreen(", "client.gui.setScreen(")
		replace("client.getOverlay()", "client.gui.overlay()")
		replace("client.getMainRenderTarget()", "client.gameRenderer.mainRenderTarget()")
		replace("client.levelRenderer.allChanged()", "client.levelExtractor.allChanged()")
		replace("Blocks.RED_CONCRETE", "Blocks.CONCRETE.pick(net.minecraft.world.item.DyeColor.RED)")
		replace("Blocks.MAGENTA_CONCRETE", "Blocks.CONCRETE.pick(net.minecraft.world.item.DyeColor.MAGENTA)")
	}
	// All kinds of creatures moved to a class of their own, and the one they were in is still there.
	replacements.regex(current.parsed >= "26.4") {
		replace("""(?<![\w.])EntityType\.([A-Z][A-Z_]+)\b""", "net.minecraft.world.entity.EntityTypes.\$1",
			"""net\.minecraft\.world\.entity\.EntityTypes\.([A-Z][A-Z_]+)\b""", "EntityType.\$1")
	}
	// Sodium up to 0.5, and Embeddium.
	replacements.string(current.parsed < "1.21") {
		replace("net.caffeinemc.mods.sodium", "me.jellysquid.mods.sodium")
		replace("net/caffeinemc/mods/sodium", "me/jellysquid/mods/sodium")
		replace("LevelSlice", "WorldSlice")
	}
}

/** Puts the finished jars of all versions and loaders together in build/release. */
tasks.register<Sync>("release") {
	group = "build"
	val name = providers.gradleProperty("archives_base_name").get()
	val version = providers.gradleProperty("mod_version").get()
	stonecutter.versions.forEach { target ->
		val (minecraft, loader) = target.project.split('-')
		dependsOn(":${target.project}:assemble")
		from("versions/${target.project}/build/libs") {
			include("$name-$loader-$minecraft-$version.jar")
		}
	}
	into(layout.buildDirectory.dir("release"))
}
