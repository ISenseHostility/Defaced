plugins {
	id("net.fabricmc.fabric-loom")
}

apply(from = rootProject.file("gradle/common.gradle"))
apply(from = rootProject.file("gradle/modrinth.gradle"))

dependencies {
	minecraft("com.mojang:minecraft:${stonecutter.current.version}")
	implementation("net.fabricmc:fabric-loader:${property("loader_version")}")
	implementation("net.fabricmc.fabric-api:fabric-api:${property("fabric_api_version")}")
	compileOnly("maven.modrinth:sodium:${property("sodium_version")}")
}

loom.mods {
	create("skindeep") { sourceSet(sourceSets["main"]) }
	create("skindeep_test") { sourceSet(sourceSets["testmod"]) }
}
