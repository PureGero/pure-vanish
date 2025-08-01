plugins {
    `java-library`
    id("io.papermc.paperweight.userdev") version "1.7.1"
}

dependencies {
    paperweight.devBundle("io.multipaper.shreddedpaper", providers.gradleProperty("minecraftVersion").get())
}

repositories {
    mavenLocal()
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(21))
}

tasks.withType<JavaCompile> {
    options.release = 21
}

tasks.processResources {
    expand(
        "group" to project.group,
        "version" to project.version
    )
}