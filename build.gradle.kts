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
}

tasks.test {
    useJUnitPlatform()
}

application {
    mainClass.set("pravochat.server.ApplicationKt")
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