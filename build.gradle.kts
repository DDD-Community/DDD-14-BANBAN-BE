plugins {
	java
	id("org.springframework.boot") version "4.1.3"
	id("io.spring.dependency-management") version "1.1.7"
	id("com.diffplug.spotless") version "8.12.0"
}

group = "com.banban"
version = "0.0.1-SNAPSHOT"

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(25)
	}
}

repositories {
	mavenCentral()
}

extra["springAiVersion"] = "2.0.3"
extra["springModulithVersion"] = "2.1.1"
val querydslVersion = "7.8"

dependencies {
	// Web
	implementation("org.springframework.boot:spring-boot-starter-webmvc")
	implementation("org.springframework.boot:spring-boot-starter-validation")
	implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:3.2.1")

	// Actuator
	implementation("org.springframework.boot:spring-boot-starter-actuator")

	// Security
	implementation("org.springframework.boot:spring-boot-starter-security")
	implementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")

	// DB
	implementation("org.springframework.boot:spring-boot-starter-data-jpa")
	implementation("org.springframework.boot:spring-boot-starter-flyway")
	implementation("org.flywaydb:flyway-database-postgresql")
	runtimeOnly("org.postgresql:postgresql")

	// QueryDSL
	implementation("io.github.openfeign.querydsl:querydsl-jpa:$querydslVersion")
	annotationProcessor("io.github.openfeign.querydsl:querydsl-apt:$querydslVersion:jpa")
	annotationProcessor("jakarta.persistence:jakarta.persistence-api")

	// AI
	implementation("org.springframework.ai:spring-ai-starter-model-openai")

	// HTML, RSS
	implementation("org.jsoup:jsoup:1.24.1")

	// Push
	implementation("com.google.firebase:firebase-admin:9.12.0")

	// Architecture
	implementation("org.springframework.modulith:spring-modulith-starter-core")

	// Lombok
	compileOnly("org.projectlombok:lombok")
	annotationProcessor("org.projectlombok:lombok")
	testCompileOnly("org.projectlombok:lombok")
	testAnnotationProcessor("org.projectlombok:lombok")

	// Test
	testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
	testImplementation("org.springframework.boot:spring-boot-starter-security-test")
	testImplementation("org.springframework.boot:spring-boot-starter-data-jpa-test")
	testImplementation("org.springframework.boot:spring-boot-starter-flyway-test")
	testImplementation("org.springframework.boot:spring-boot-testcontainers")
	testImplementation("org.testcontainers:testcontainers-junit-jupiter")
	testImplementation("org.testcontainers:testcontainers-postgresql")
	testImplementation("com.tngtech.archunit:archunit-junit5:1.5.1")
	testImplementation("org.springframework.modulith:spring-modulith-starter-test")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

dependencyManagement {
	imports {
		mavenBom("org.springframework.ai:spring-ai-bom:${property("springAiVersion")}")
		mavenBom("org.springframework.modulith:spring-modulith-bom:${property("springModulithVersion")}")
	}
}

// Spring Modulith가 기본 모듈 탐지 전략 대신 PortInDetectionStrategy를 쓰게 한다
tasks.withType<Test> {
	systemProperty("spring.modulith.detection-strategy", "com.banban.ddeulgak.architecture.PortInDetectionStrategy")
}

tasks.test {
	useJUnitPlatform {
		excludeTags("integration")
	}
}

val integrationTest by tasks.registering(Test::class) {
	description = "Runs tests that need Docker (Testcontainers)."
	group = "verification"
	testClassesDirs = sourceSets.test.get().output.classesDirs
	classpath = sourceSets.test.get().runtimeClasspath
	useJUnitPlatform {
		includeTags("integration")
	}
	shouldRunAfter(tasks.test)
}

tasks.check {
	dependsOn(integrationTest)
}

spotless {
	java {
		googleJavaFormat("2.0.0")
		removeUnusedImports()
		target("src/**/*.java")
	}
}
