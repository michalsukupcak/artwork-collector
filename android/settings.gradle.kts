// Google's mirror of Maven Central comes first: Maven Central often refuses GitHub's build machines (429).
val centralMirror = "https://maven-central.storage-download.googleapis.com/maven2/"

pluginManagement {
    repositories {
        google()
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositories {
        google()
        maven(centralMirror)
        mavenCentral()
    }
}
rootProject.name = "artwork-collector"
include(":app")
