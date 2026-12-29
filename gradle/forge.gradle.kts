plugins {
	id("java-library")
	id("net.minecraftforge.gradle")
	id("net.minecraftforge.jarjar")
}

apply(from = rootProject.file("gradle/common.gradle"))

val obfuscated = stonecutter.current.version.startsWith("1.")

minecraft {
	if (obfuscated) {
		mappings("official", stonecutter.current.version)
	}
}

repositories {
	minecraft.mavenizer(this)
	maven(fg.forgeMaven)
	maven(fg.minecraftLibsMaven)
	mavenCentral()
}

if (hasProperty("mixinextras_version")) {
	jarJar.register {
		archiveClassifier = null
	}
	tasks.named<Jar>("jar") {
		archiveClassifier = "slim"
	}
}

dependencies {
	implementation(minecraft.dependency("net.minecraftforge:forge:${stonecutter.current.version}-${property("forge_version")}"))
	// Newer versions of Forge bring this along.
	findProperty("mixinextras_version")?.let {
		compileOnly("io.github.llamalad7:mixinextras-common:$it")
		runtimeOnly("io.github.llamalad7:mixinextras-forge:$it")
		"jarJar"("io.github.llamalad7:mixinextras-forge:$it")
	}
}

tasks.named<Jar>("jar") {
	manifest.attributes["MixinConfigs"] = "skindeep.mixins.json,skindeep.client.mixins.json"
}
