pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        maven { url = uri("https://maven.fabricmc.net/") }
        maven { url = uri("https://maven.kikugie.dev/releases") }
    }
}

plugins {
    id("dev.kikugie.stonecutter") version "0.10.1"
}

rootProject.name = "ic2port-fabric-26"

include(":ic2-core")
project(":ic2-core").projectDir = file("../ic2-core")

stonecutter {
    create(rootProject) {
        versions("26.1.2", "26.2", "26.3", "26.4.1")
        vcsVersion = "26.1.2"
    }
}
