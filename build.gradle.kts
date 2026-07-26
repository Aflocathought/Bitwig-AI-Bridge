plugins {
    kotlin("jvm") version "2.2.0"
}

group = "dev.codex.bitwig"
version = "0.54.0"

repositories {
    mavenCentral()
    maven("https://maven.bitwig.com/")
}

dependencies {
    compileOnly("com.bitwig:extension-api:25")
    implementation("com.google.code.gson:gson:2.13.1")
    testImplementation(kotlin("test"))
}

tasks.test {
    useJUnitPlatform()
}
kotlin {
    jvmToolchain(21)
}

tasks.jar {
    archiveFileName.set("BitwigAiBridge.bwextension")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE

    // Bitwig provides extension-api itself, but Kotlin's runtime must travel
    // inside the .bwextension archive.
    from({
        configurations.runtimeClasspath.get().map {
            if (it.isDirectory) it else zipTree(it)
        }
    })
}
