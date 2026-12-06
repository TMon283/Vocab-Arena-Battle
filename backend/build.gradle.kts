import org.springframework.boot.gradle.plugin.SpringBootPlugin

plugins {
    java
    id("org.springframework.boot") version "4.1.0"
}

group = "com.vocabarena"
version = "0.1.0-SNAPSHOT"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    // Gradle-native BOM import: no separate dependency-management plugin needed.
    implementation(platform(SpringBootPlugin.BOM_COORDINATES))
    implementation("org.springframework.boot:spring-boot-starter")
    // ADR-001 / SAD §11: REST API (M3.7 solo practice)
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    // ADR-002: accounts, sessions, Google sign-in
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("org.springframework.boot:spring-boot-starter-oauth2-client")
    // ADR-016: plain JDBC + Flyway migrations on PostgreSQL
    implementation("org.springframework.boot:spring-boot-starter-jdbc")
    implementation("org.springframework.boot:spring-boot-starter-flyway")
    // ADR-011 / M4.4: realtime gateway (plain WebSocket, no STOMP), approved 2026-12-07
    implementation("org.springframework.boot:spring-boot-starter-websocket")
    runtimeOnly("org.flywaydb:flyway-database-postgresql")
    runtimeOnly("org.postgresql:postgresql")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    // ADR-016: integration tests against a real PostgreSQL in Docker
    testImplementation("org.springframework.boot:spring-boot-testcontainers")
    testImplementation("org.testcontainers:testcontainers-postgresql")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}
