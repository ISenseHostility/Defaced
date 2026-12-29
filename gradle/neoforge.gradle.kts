plugins {
	id("net.neoforged.moddev")
}

apply(from = rootProject.file("gradle/common.gradle"))
apply(from = rootProject.file("gradle/modrinth.gradle"))

neoForge {
	version = property("neoforge_version") as String
	addModdingDependenciesTo(sourceSets["testmod"])
	mods {
		create("defaced") { sourceSet(sourceSets["main"]) }
		create("defaced_test") { sourceSet(sourceSets["testmod"]) }
	}
}

dependencies {
	compileOnly("maven.modrinth:sodium:${property("sodium_version")}")
}
