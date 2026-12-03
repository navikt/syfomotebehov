group = "no.nav.syfo"

plugins {
    id("java")
    alias(libs.plugins.spring.boot)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.spring)
}

repositories {
    mavenCentral()
    maven(url = "https://packages.confluent.io/maven/")
    maven {
        url = uri("https://github-package-registry-mirror.gc.nav.no/cached/maven-release")
    }
}

dependencies {
    implementation(platform(org.springframework.boot.gradle.plugin.SpringBootPlugin.BOM_COORDINATES))

    constraints {
        implementation(libs.lz4.java) {
            because("GHSA-mcr4-qmvw-px4g, GHSA-gm45-99xc-r7wv, GHSA-343h-94h5-c4wr, GHSA-48mj-8f7c-7qfm")
        }
        implementation(libs.snappy.java) {
            because("GHSA-gwq9-9ffj-mvrv, GHSA-q233-g92q-qxp6, GHSA-xqrx-qh46-34m7")
        }
        implementation(libs.guava) {
            because("GHSA-xxph-c9ww-hj94")
        }
    }

    lockConstraintToVersion(dependencyVersion = springBootVersion(), lockToVersion = "4.1.2") {
        // Override every Netty module together: mixing versions breaks the native epoll transport (#811).
        implementation(platform(libs.netty.bom)) {
            because("CVE in lower versions")
        }
    }

    implementation(kotlin("stdlib"))
    implementation(kotlin("reflect"))
    implementation("org.apache.httpcomponents.client5:httpclient5")
    implementation(libs.jackson.module.kotlin)
    implementation(libs.jackson.core)
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-jersey")
    implementation("org.springframework.boot:spring-boot-starter-cache")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-webflux")
    implementation("org.springframework.boot:spring-boot-starter-flyway")

    implementation("io.micrometer:micrometer-registry-prometheus")
    implementation(libs.token.validation.spring)
    implementation("org.springframework.kafka:spring-kafka") {
        exclude(group = "log4j", module = "log4j")
    }

    implementation(libs.logstash.logback.encoder)
    implementation(libs.esyfo.logger)
    implementation("ch.qos.logback:logback-classic")

    implementation(libs.kafka.avro.serializer) {
        exclude(group = "org.apache.kafka", module = "kafka-clients")
    }
    implementation(libs.isdialogmote.schema)
    implementation(libs.javax.inject)

    implementation(libs.commons.text)
    implementation(libs.mina.core)
    implementation(libs.nimbus.jose.jwt)
    implementation(libs.owasp.java.html.sanitizer)
    implementation(libs.jsoup)
    implementation(libs.jakarta.ws.rs.api)

    implementation(libs.flyway.core)
    implementation(libs.flyway.database.postgresql)
    implementation(libs.hikaricp)
    implementation(libs.postgresql)

    testImplementation("org.springframework.boot:spring-boot-starter-flyway-test")
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.token.validation.spring.test)
    testImplementation("org.springframework.kafka:spring-kafka-test")
    testImplementation("org.springframework.boot:spring-boot-starter-test") {
        exclude(module = "junit")
    }
    testImplementation(libs.kotest.runner.junit5)

    testImplementation(libs.kotest.extensions.spring)
    testImplementation(libs.mockk)
    testImplementation(libs.springmockk)
    testImplementation("org.springframework.boot:spring-boot-testcontainers")
    testImplementation(libs.kotest.extensions.testcontainers)
    testImplementation(libs.testcontainers)
    testImplementation(libs.testcontainers.kafka)
    testImplementation(libs.testcontainers.postgresql)
    testImplementation(libs.testcontainers.junit.jupiter)
    testImplementation(libs.kotest.assertions.core)
    testImplementation(libs.kotest.property)
    testImplementation(libs.kotest.extensions.wiremock)
}

java.toolchain {
    languageVersion.set(JavaLanguageVersion.of(25))
}

tasks {
    named<org.springframework.boot.gradle.tasks.bundling.BootJar>("bootJar") {
        this.archiveFileName.set("app.jar")
    }
    named("check") {
        dependsOn("ktlintCheck")
    }
    withType<Test> {
        useJUnitPlatform()
        environment("SPRING_PROFILES_ACTIVE", "unittest")
    }

    register<org.springframework.boot.gradle.tasks.run.BootRun>("bootRunLocal") {
        group = "application"
        description = "Runs the app locally using LocalApplication (TestContainers + MockOAuth2Server)"
        mainClass.set("no.nav.syfo.LocalApplicationKt")
        classpath(sourceSets.test.get().runtimeClasspath)
    }
}

fun <T> T.lockConstraintToVersion(
    dependencyVersion: String,
    lockToVersion: String,
    block: T.() -> Unit,
) {
    if (dependencyVersion == lockToVersion) {
        block()
    } else {
        throw GradleException(
            "Dependency locked to: $lockToVersion. " +
                "Current version: $dependencyVersion. " +
                "Remove override or bump locked version.",
        )
    }
}

fun springBootVersion(): String =
    org.springframework.boot.gradle.plugin.SpringBootPlugin::class.java
        .`package`.implementationVersion
