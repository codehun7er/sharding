plugins {
    kotlin("jvm") version "2.1.20"
    application
}

group = "com.codehun7er"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    implementation("com.fasterxml.jackson.core:jackson-databind:2.18.2")
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin:2.18.2")
    implementation("org.knowm.xchart:xchart:3.8.8")

    testImplementation(kotlin("test"))
}

tasks.test {
    useJUnitPlatform()
}

kotlin {
    jvmToolchain(22)
}

application {
    mainClass.set("com.codehun7er.cli.CliMainKt")
}

tasks.register<JavaExec>("runNode") {
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.codehun7er.node.ShardNodeMainKt")
    standardInput = System.`in`
}

tasks.register<JavaExec>("runRouter") {
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.codehun7er.router.RouterMainKt")
    standardInput = System.`in`
}

tasks.register<JavaExec>("runCli") {
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.codehun7er.cli.CliMainKt")
    standardInput = System.`in`
}

tasks.register<JavaExec>("runBenchmarks") {
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.codehun7er.benchmark.BenchmarkRunnerKt")
    standardInput = System.`in`
}
