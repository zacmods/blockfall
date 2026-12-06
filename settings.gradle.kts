pluginManagement {
    repositories {
        maven {
            name = "Fabric"
            url = uri("https://maven.fabricmc.net/")
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

rootProject.name = "blockfall"

// The game logic on its own (plain Java, unit-tested).
include("blockfall-core")
// The Fabric mod for Minecraft Java Edition 26.3.
include("blockfall-fabric")
