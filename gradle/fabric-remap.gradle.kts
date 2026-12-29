// Fabric for Minecraft before 26.1, which still has to be translated from its scrambled names.
plugins {
	id("net.fabricmc.fabric-loom-remap")
}

apply(from = rootProject.file("gradle/common.gradle"))
apply(from = rootProject.file("gradle/modrinth.gradle"))

dependencies {
	minecraft("com.mojang:minecraft:${stonecutter.current.version}")
	mappings(loom.officialMojangMappings())
	modImplementation("net.fabricmc:fabric-loader:${property("loader_version")}")
	modImplementation("net.fabricmc.fabric-api:fabric-api:${property("fabric_api_version")}")
	modCompileOnly("maven.modrinth:sodium:${property("sodium_version")}")
}

loom.mods {
	create("skindeep") { sourceSet(sourceSets["main"]) }
	create("skindeep_test") { sourceSet(sourceSets["testmod"]) }
}

tasks.register<net.fabricmc.loom.task.RemapJarTask>("remapTestmodJar") {
	inputFile = tasks.named<Jar>("testmodJar").flatMap { it.archiveFile }
	classpath.from(sourceSets["testmod"].compileClasspath)
	archiveClassifier = "tests-remapped"
}
