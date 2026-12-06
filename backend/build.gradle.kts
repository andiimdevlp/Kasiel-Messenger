plugins {
    kotlin("jvm") version "2.3.21"
    kotlin("plugin.serialization") version "2.3.21"
    application
}

group = "com.kasiel"
version = "0.1.0"

repositories {
    mavenCentral()
}

dependencies {
    implementation("io.ktor:ktor-server-core:3.6.2")
    implementation("io.ktor:ktor-server-netty:3.6.2")
    implementation("io.ktor:ktor-server-content-negotiation:3.6.2")
    implementation("io.ktor:ktor-serialization-kotlinx-json:3.6.2")
    implementation("io.ktor:ktor-server-websockets:3.6.2")
    implementation("io.ktor:ktor-server-status-pages:3.6.2")
    implementation("io.ktor:ktor-server-call-logging:3.6.2")
    implementation("ch.qos.logback:logback-classic:1.5.20")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
    implementation("software.amazon.awssdk:s3:2.60.0")

    testImplementation("io.ktor:ktor-server-test-host:3.6.2")
    testImplementation("io.ktor:ktor-client-content-negotiation:3.6.2")
    testImplementation("io.ktor:ktor-client-websockets:3.6.2")
    testImplementation("org.jetbrains.kotlin:kotlin-test-junit:2.3.21")
}

kotlin {
    jvmToolchain(21)
}

application {
    mainClass.set("com.kasiel.backend.ApplicationKt")
}

tasks.test {
    useJUnit()
}
