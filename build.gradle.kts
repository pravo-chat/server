import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar
import org.gradle.jvm.tasks.Jar

plugins {
    kotlin("jvm") version "2.2.20"
    kotlin("plugin.serialization") version "2.2.20"
    application
    id("com.github.johnrengelman.shadow") version "8.1.1"
}

group = "gradle-tester"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    implementation("io.ktor:ktor-server-core-jvm:3.0.1")
    implementation("io.ktor:ktor-server-netty-jvm:3.0.1")
    implementation("io.ktor:ktor-server-cors-jvm:3.0.1")
    implementation("ch.qos.logback:logback-classic:1.5.12")
    implementation("io.ktor:ktor-client-core-jvm:3.0.1")
    implementation("io.ktor:ktor-client-cio-jvm:3.0.1")
    implementation("io.ktor:ktor-client-okhttp-jvm:3.0.1")
    implementation("io.ktor:ktor-server-content-negotiation-jvm:3.0.1")
    implementation("io.ktor:ktor-serialization-kotlinx-json-jvm:3.0.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation(platform("com.google.cloud:libraries-bom:26.37.0"))
    implementation("com.google.cloud:google-cloud-firestore")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.9.0")
    implementation("com.aallam.openai:openai-client:4.0.0")

    testImplementation(kotlin("test"))
    testImplementation("io.ktor:ktor-client-mock-jvm:3.0.1")
    testImplementation("io.ktor:ktor-server-test-host-jvm:3.0.1")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    testImplementation("io.mockk:mockk:1.13.13")
}

tasks.test {
    useJUnitPlatform()
}

application {
    mainClass.set("pravochat.server.ApplicationKt")
}

tasks.named<JavaExec>("run") {
    val credentialsFile = rootProject.file("pravochat-key.json")
    val openAiEnvFile = rootProject.file(".env.openai")

    doFirst {
        if (!credentialsFile.exists()) {
            logger.warn(
                "Firestore credentials file pravochat-key.json not found in project root. " +
                    "Set GOOGLE_APPLICATION_CREDENTIALS manually before running."
            )
        }
        if (!openAiEnvFile.exists()) {
            logger.warn(
                "OpenAI environment file .env.openai not found in project root. " +
                    "Set OPENAI_API_KEY manually or create the file."
            )
        }
    }

    if (credentialsFile.exists()) {
        environment("GOOGLE_APPLICATION_CREDENTIALS", credentialsFile.absolutePath)
    }
    environment.putIfAbsent("FIRESTORE_PROJECT_ID", "pravochat-477707")
    environment.putIfAbsent("FIRESTORE_DATABASE_ID", "(default)")

    if (openAiEnvFile.exists()) {
        openAiEnvFile
            .readLines()
            .asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .mapNotNull { line ->
                val parts = line.split("=", limit = 2)
                if (parts.size == 2) {
                    parts[0].trim() to parts[1].trim()
                } else {
                    logger.warn(".env.openai has an invalid line: $line")
                    null
                }
            }
            .forEach { (key, value) ->
                if (environment[key] == null) {
                    environment(key, value)
                }
            }
    }
}

tasks.withType<ShadowJar> {
    archiveBaseName.set("pravochat-server")
    archiveClassifier.set("all")
    mergeServiceFiles()
    manifest {
        attributes["Main-Class"] = "pravochat.server.ApplicationKt"
    }
}

tasks.named<Jar>("jar") {
    manifest {
        attributes["Main-Class"] = "pravochat.server.ApplicationKt"
    }
}

tasks.named("build") {
    dependsOn("shadowJar")
}

kotlin {
    jvmToolchain(21)
}