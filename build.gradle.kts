import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar
import net.minecrell.pluginyml.bukkit.BukkitPluginDescription

plugins {
    java
    `java-library`

    alias(libs.plugins.pluginyml)
    alias(libs.plugins.shadow)
    alias(libs.plugins.minotaur)
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(21))
}

tasks {
    compileJava.configure {
        options.release.set(21)
    }

    withType<AbstractArchiveTask>().configureEach {
        isPreserveFileTimestamps = false
        isReproducibleFileOrder = true
    }
}

configurations.all {
    attributes.attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 21)
}

version = "8.0.2-SNAPSHOT"

repositories {
    mavenCentral()
    maven { url = uri("https://repo.papermc.io/repository/maven-public/") }
    maven { url = uri("https://repo.mikeprimm.com/") }
    maven { url = uri("https://maven.enginehub.org/repo/") }
}

dependencies {
    compileOnly(libs.plotsquaredCore) {
        exclude(group = "worldedit-core")
    }
    compileOnly(libs.paper)
    compileOnly(libs.worldedit)
    compileOnly(libs.dynmapCore) { isTransitive = false }
    compileOnly(libs.dynmapApi) { isTransitive = false }
    compileOnly(libs.squaremapApi) { isTransitive = false }
    implementation(libs.bstatsBukkit)
    implementation(libs.bstatsBase)
}

tasks.named<ShadowJar>("shadowJar") {
    archiveClassifier.set(null as String?)
    relocate("org.bstats", "com.plotsquared.plot2map.metrics")
}

bukkit {
    name = "Plot2Map"
    main = "com.plotsquared.plot2map.Plot2MapPlugin"
    authors = listOf("Empire92", "NotMyFault", "dordsor21")
    apiVersion = "1.20"
    description = "This plugin adds a marker around claimed PlotSquared plots on dynmap and squaremap"
    version = rootProject.version.toString()
    depend = listOf("PlotSquared")
    softDepend = listOf("dynmap", "squaremap")
    website = "https://modrinth.com/plugin/plot2map"
    commands {
        register("plotmap") {
            description = "Shows a link to a plot on the web map"
            usage = "/plotmap [plot]"
            permission = "plot2map.command.plotmap"
        }
    }
    permissions {
        register("plot2map.command.plotmap") {
            description = "Allows using /plotmap"
            default = BukkitPluginDescription.Permission.Default.TRUE
        }
    }
}

tasks.named("build").configure {
    dependsOn("shadowJar")
}

val supportedVersions = listOf("1.20.1", "1.20.2", "1.21.11", "26.1.2", "26.2", "26.3", "26.4", "26.4.1")

modrinth {
    token.set(System.getenv("MODRINTH_TOKEN"))
    projectId.set("hNV83DVc")
    versionName.set("${project.version}")
    versionNumber.set("${project.version}")
    versionType.set("release")
    uploadFile.set(file("build/libs/${rootProject.name}-${project.version}.jar"))
    gameVersions.addAll(supportedVersions)
    loaders.addAll(listOf("paper", "spigot"))
    // Modrinth doesn't support relative image links
    syncBodyFrom.set(rootProject.file("README.md").readText().replace(
            "](.github/images/",
            "](https://raw.githubusercontent.com/IntellectualSites/Plot2Map/main/.github/images/"
    ))
    changelog.set(System.getenv("RELEASE_CHANGELOG")
            ?: "The changelog is available on GitHub: https://github.com/IntellectualSites/Plot2Map/releases/tag/${project.version}")
    dependencies {
        optional.project("dynmap")
        optional.project("squaremap")
    }
}
