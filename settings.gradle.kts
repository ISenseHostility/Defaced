pluginManagement {
	repositories {
		maven("https://maven.fabricmc.net/") { name = "Fabric" }
		maven("https://maven.neoforged.net/releases/") { name = "NeoForged" }
		maven("https://maven.minecraftforge.net/") { name = "Forge" }
		maven("https://maven.kikugie.dev/releases") { name = "KikuGie" }
		gradlePluginPortal()
		mavenCentral()
	}
}

plugins {
	id("dev.kikugie.stonecutter") version "0.10.2"
	id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "defaced"

// One source tree for every version and loader. Differences are marked in the code with //? comments; see README.md.
stonecutter {
	create(rootProject) {
		fun target(minecraft: String, loader: String, script: String = loader) {
			version("$minecraft-$loader", minecraft).buildscript = "gradle/$script.gradle.kts"
		}
		target("1.20.1", "fabric", "fabric-remap")
		target("1.20.1", "forge", "legacyforge") // Also runs on NeoForge for 1.20.1, which still is Forge under another name.
		target("1.21.1", "fabric", "fabric-remap")
		target("1.21.1", "forge")
		target("1.21.1", "neoforge")
		target("26.1.2", "fabric")
		target("26.1.2", "forge")
		target("26.1.2", "neoforge")
		target("26.4.1", "fabric")
		target("26.4.1", "forge")
		target("26.4.1", "neoforge")
		vcsVersion = "1.21.1-fabric"
	}
}
