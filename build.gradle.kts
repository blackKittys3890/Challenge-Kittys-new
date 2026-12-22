import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    kotlin("jvm") version "2.4.10"
    kotlin("plugin.serialization") version "2.4.10"
    id("com.gradleup.shadow") version "9.2.2"
    id("io.papermc.paperweight.userdev") version "2.0.0-beta.24"
    id("xyz.jpenilla.run-paper") version "3.1.0"
}

val commandAPIVersion = "12.1.0"

group = "io.github.black_Kittys22"
version = "1.0"

repositories {
    mavenCentral()
    gradlePluginPortal()
    maven("https://repo.codemc.io/repository/maven-releases/")
    maven("https://s01.oss.sonatype.org/content/repositories/snapshots/")
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://m2.dv8tion.net/releases")
    // Hinzufügen des Repositories für Simple Voice Chat
    maven("https://maven.maxhenkel.de/repository/public/")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

paperweight.reobfArtifactConfiguration = io.papermc.paperweight.userdev.ReobfArtifactConfiguration.MOJANG_PRODUCTION

dependencies {
    // PaperMC
    paperweight.paperDevBundle("26.3.build.+")

    implementation("dev.jorel:commandapi-paper-shade:$commandAPIVersion") {
        exclude(group = "dev.jorel", module = "commandapi-paper-vh")
        exclude(group = "dev.jorel", module = "commandapi-paper-mojang-mapped")
        exclude(group = "dev.jorel", module = "commandapi-paper-nms-dependency")
    }
    implementation("dev.jorel", "commandapi-kotlin-paper", commandAPIVersion)

    // JDA (Discord-Bot)
    implementation("net.dv8tion:JDA:5.0.0-beta.20") {
        exclude(group = "org.json", module = "json")
        exclude(group = "club.minnced", module = "opus-java")
    }

    // Adventure API
    implementation("net.kyori:adventure-text-minimessage:4.14.0")
    implementation("net.kyori:adventure-api:4.14.0")

    // Simple Voice Chat API
    implementation("de.maxhenkel.voicechat:voicechat-api:2.4.0")
}

tasks.withType<KotlinCompile>().configureEach {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_25)
        freeCompilerArgs.addAll(
            "-Xjsr305=strict",
            "-Xallow-kotlin-package",
            "-opt-in=kotlin.RequiresOptIn"
        )
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = Charsets.UTF_8.name()
    options.release.set(25)
}

tasks.named("build") {
    dependsOn(tasks.named("shadowJar"))
}

tasks.withType<ShadowJar>().configureEach {
    archiveBaseName.set("Challenge-Kittys")
    archiveVersion.set(version.toString())
    archiveClassifier.set("")
    mergeServiceFiles()
}

tasks.withType<com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar>().configureEach {
    archiveBaseName.set("Challenge-Kittys")
    archiveVersion.set(version.toString())
    archiveClassifier.set("")
    mergeServiceFiles()
}