plugins {
    id("fabric-loom")
}

base {
    archivesName.set("CloudCAPE-Fabric")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(21))
}

dependencies {
    add("minecraft", "com.mojang:minecraft:${property("minecraft_version")}")
    add("mappings", loom.officialMojangMappings())
    add("modImplementation", "net.fabricmc:fabric-loader:${property("loader_version")}")
    add("modImplementation", "net.fabricmc.fabric-api:fabric-api:${property("fabric_api_version")}")
}

loom {
    mixin {
        useLegacyMixinAp.set(true)
        defaultRefmapName.set("cloudcape.refmap.json")
        add(sourceSets.main.get())
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(21)
}

val minecraftVersion = property("minecraft_version")

tasks.processResources {
    inputs.property("version", project.version)
    inputs.property("minecraft_version", minecraftVersion)
    filesMatching("fabric.mod.json") {
        expand(mapOf("version" to project.version, "minecraft_version" to minecraftVersion))
    }
}
