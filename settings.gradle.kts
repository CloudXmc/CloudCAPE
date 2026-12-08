pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net/")
        gradlePluginPortal()
        mavenCentral()
    }
    plugins {
        id("fabric-loom") version "1.17.17"
    }
}

rootProject.name = "CloudCAPE"
include("server", "client")
