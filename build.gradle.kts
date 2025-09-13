plugins {
    id("xyz.wagyourtail.unimined") version("1.3.15-SNAPSHOT")
}

object Versions {
    val minecraft = "1.8.9"
    val forge = "11.15.1.2318"
    object oneConfig {
        val launchwrapper = "1.0.0-beta+"
        override fun toString() = "0.2.2-alpha+"
    }
}

group = "me.semx11"
version = "3.2"

java.toolchain {
    languageVersion = JavaLanguageVersion.of(8)
}

repositories {
    maven("https://repo.polyfrost.org/releases") {
        name = "Polyfrost Releases"
    }

    maven("https://repo.polyfrost.org/snapshots") {
        name = "Polyfrost Snapshots"
    }
}

unimined.minecraft {
    version = Versions.minecraft

    mappings {
        mcp("stable", "22-1.8.9")
    }

    minecraftForge {
        loader("${Versions.forge}-${Versions.minecraft}")
        atDependency = dependencies.create("net.neoforged:accesstransformers:9.0.3")
        atMainClass = "net.neoforged.accesstransformer.TransformerProcessor"
    }

    runs.config("server") {
        enabled = false
    }

    runs.config("client") {
        classpath = classpath.filter { !it.isDirectory }
        classpath(tasks.named<Jar>("jar").flatMap { it.archiveFile })

        args("--tweakClass", "org.polyfrost.oneconfig.loader.stage0.LaunchWrapperTweaker")
    }
}

configurations.named("minecraftLibraries") {
    resolutionStrategy.eachDependency {
        if (requested.group == "org.lwjgl.lwjgl") {
            useVersion("2.9.4+legacyfabric.10")
        }
    }
}

val shade: Configuration by configurations.creating {
    isTransitive = false
    configurations["implementation"].extendsFrom(this)
}

dependencies {
    compileOnly("org.spongepowered:mixin:0.8.7")
    compileOnly("io.github.llamalad7:mixinextras-common:0.5.0")

    compileOnly("cc.polyfrost:oneconfig-1.8.9-forge:${Versions.oneConfig}")
    shade("cc.polyfrost:oneconfig-wrapper-launchwrapper:${Versions.oneConfig.launchwrapper}")
}

tasks.named<xyz.wagyourtail.unimined.api.minecraft.task.RemapJarTask>("remapJar") {
    asJar {
        manifest.attributes(
            "ModSide" to "CLIENT",
            "ForceLoadAsMod" to true,
            "TweakOrder" to "0",
            "MixinConfigs" to "mixins.autotip.json",
            "TweakClass" to "cc.polyfrost.oneconfig.loader.stage0.LaunchWrapperTweaker"
        )

        from(shade.map {
            if (it.isDirectory) it else zipTree(it)
        })
    }

    mixinRemap {
        enableBaseMixin()
        enableMixinExtra()
        disableRefmap()
    }
}

tasks.assemble {
    dependsOn("remapJar")
}

tasks.processResources {
    inputs.property("version", project.version)

    filesMatching("mcmod.info") {
        expand("version" to project.version)
    }
}

