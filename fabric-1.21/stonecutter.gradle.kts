plugins {
    id("dev.kikugie.stonecutter")
    id("net.fabricmc.fabric-loom-remap") version "1.14.10" apply false
}

stonecutter.active("1.21.1") /* [SC] DO NOT EDIT */

project(":ic2-core") {
    apply(plugin = "java-library")
    group = "com.ic2port"
    version = (findProperty("releaseVersion") ?: findProperty("mod_version") ?: "0.9.4-RC").toString()

    repositories {
        mavenCentral()
    }

    configure<JavaPluginExtension> {
        toolchain {
            languageVersion.set(JavaLanguageVersion.of(21))
        }
        withSourcesJar()
    }

    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release.set(8)
    }
}

tasks.register("chiseledCheck") {
    group = "verification"
    dependsOn(subprojects.filter { it.name != "ic2-core" }.map { ":${it.name}:check" })
}

tasks.register("chiseledBuild") {
    group = "build"
    dependsOn(subprojects.filter { it.name != "ic2-core" }.map { ":${it.name}:build" })
}
