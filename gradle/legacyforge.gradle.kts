// Forge for 1.20.1. NeoForge's tools handle it well, and the jar works on both.
plugins {
	id("net.neoforged.moddev.legacyforge")
}

apply(from = rootProject.file("gradle/common.gradle"))
apply(from = rootProject.file("gradle/modrinth.gradle"))

legacyForge {
	version = "${stonecutter.current.version}-${property("forge_version")}"
	addModdingDependenciesTo(sourceSets["testmod"])
	mods {
		create("skindeep") { sourceSet(sourceSets["main"]) }
		create("skindeep_test") { sourceSet(sourceSets["testmod"]) }
	}
}

mixin {
	add(sourceSets["main"], "skindeep.refmap.json")
	config("skindeep.mixins.json")
	config("skindeep.client.mixins.json")
	config("skindeep.sodium.mixins.json")
}

dependencies {
	annotationProcessor("org.spongepowered:mixin:0.8.5:processor")
	compileOnly(annotationProcessor("io.github.llamalad7:mixinextras-common:${property("mixinextras_version")}")!!)
	implementation(jarJar("io.github.llamalad7:mixinextras-forge:${property("mixinextras_version")}")!!)
	modCompileOnly("maven.modrinth:embeddium:${property("embeddium_version")}")
}

obfuscation {
	reobfuscate(tasks.named<Jar>("testmodJar"), sourceSets["main"]) {
		archiveClassifier = "tests-remapped"
		// Without these it can't tell which methods the tests call through the mod's own classes are really the game's.
		libraries.from(sourceSets["main"].output)
	}
}

tasks.jar {
	manifest.attributes("MixinConfigs" to "skindeep.mixins.json,skindeep.client.mixins.json,skindeep.sodium.mixins.json")
}
