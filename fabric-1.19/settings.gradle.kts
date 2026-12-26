pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        maven { url = uri("https://maven.fabricmc.net/") }
        maven { url = uri("https://maven.kikugie.dev/releases") }
    }
}

plugins {
    id("dev.kikugie.stonecutter") version "0.9.8"
}

rootProject.name = "ic2port-fabric-1.19"

include(":ic2-core")
project(":ic2-core").projectDir = file("../ic2-core")

stonecutter {
    create(rootProject) {
        versions("1.19.4", "1.19.2", "1.18.2")
        vcsVersion = "1.19.4"
    }
}
