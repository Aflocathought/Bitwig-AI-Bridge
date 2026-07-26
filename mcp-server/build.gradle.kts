plugins {
    kotlin("jvm") version "2.2.0"
    application
}

group = "dev.codex.bitwig"
version = "0.67.0"

repositories {
    mavenCentral()
}

dependencies {
    implementation(platform("io.modelcontextprotocol.sdk:mcp-bom:2.0.0"))
    implementation("io.modelcontextprotocol.sdk:mcp")
    implementation("com.google.code.gson:gson:2.13.1")
    runtimeOnly("org.slf4j:slf4j-nop:2.0.17")
    testImplementation(kotlin("test"))
}

application {
    mainClass.set("dev.codex.bitwig.mcp.BitwigMcpServerKt")
}

tasks.test {
    useJUnitPlatform()
}

kotlin {
    jvmToolchain(21)
}

tasks.jar {
    archiveFileName.set("bitwig-ai-bridge-mcp-${project.version}.jar")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    manifest.attributes["Main-Class"] = application.mainClass.get()
    exclude("META-INF/*.SF", "META-INF/*.RSA", "META-INF/*.DSA")
    from({
        configurations.runtimeClasspath.get().map {
            if (it.isDirectory) it else zipTree(it)
        }
    })
}
