plugins {
    base
}

allprojects {
    group = "com.cloudxmc.cloudcape"
    version = "1.0.13"
}

tasks.register<Zip>("installationBundle") {
    dependsOn(":server:jar", ":client:remapJar")
    archiveFileName.set("CloudCAPE-install-${project.version}.zip")
    destinationDirectory.set(layout.buildDirectory.dir("distributions"))
    from("server/build/libs/CloudCAPE-Folia-${project.version}.jar") { into("server") }
    from("client/build/libs/CloudCAPE-Fabric-${project.version}.jar") { into("client") }
    from(listOf("README.md", "WEBSITE_API.md")) { into("docs") }
}
