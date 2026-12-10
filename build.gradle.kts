import dev.isxander.mtk.manifests.spec.ModManifestSpec.DependencyType
import dev.isxander.mtk.manifests.spec.ModManifestSpec.Side
import dev.isxander.mtk.multiloader.utils.ngRuns
import me.modmuss50.mpp.platforms.modrinth.ModrinthEnvironment
import org.gradle.api.tasks.bundling.Jar

plugins {
    id("net.fabricmc.fabric-loom") version "1.18.4" apply false
    id("net.neoforged.gradle.userdev") version "7.1.39" apply false

    id("dev.isxander.mtk.multiloader") version "0.1.11"
    id("dev.isxander.mtk.manifests") version "0.1.5"

    id("me.modmuss50.mod-publish-plugin") version "2.2.1"
}

fun prop(name: String): String =
    findProperty(name)?.toString() ?: throw IllegalArgumentException("Missing property: $name")

val minecraftVersion = prop("deps.mc")
val artifactVersion = "${prop("mod.version")}-$minecraftVersion"

val gitBranchName = providers.exec { commandLine("git", "rev-parse", "--abbrev-ref", "HEAD") }
    .standardOutput.asText.get().trim()

group = "com.danrus.pas"
version = artifactVersion

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

repositories {
    mavenCentral()
    maven("https://maven.fabricmc.net/")
    maven("https://maven.neoforged.net/releases")
    maven("https://api.modrinth.com/maven")
    // YACL and its dependencies
    maven("https://maven.isxander.dev/releases/")
    maven("https://maven.quiltmc.org/repository/release/")
    // Mod Menu and its dependencies
    maven("https://maven.terraformersmc.com/releases/")
    maven("https://maven.nucleoid.xyz/")
    // Armor Poser
    maven("https://maven.saps.dev/releases")
    maven("https://raw.githubusercontent.com/Fuzss/modresources/main/maven/")
}

ngRuns {
    configureEach {
        if (name == "neoforgeClient") {
            programArguments(
                "--username", "Dev",
                "--uuid", "00000000000000000000000000000000",
                "--accessToken", "0"
            )
        }
    }
}

dependencies {
    minecraft("com.mojang:minecraft:$minecraftVersion")
    fabricLoader("net.fabricmc:fabric-loader:${prop("deps.fabric")}")
    neoforgeImplementation("net.neoforged:neoforge:${prop("deps.neoforge")}")

    fabricImplementation("net.fabricmc.fabric-api:fabric-api:${prop("deps.fapi")}")
    fabricImplementation("com.terraformersmc:modmenu:${prop("deps.modmenu")}")

    // Optional integrations live in the common source set, so their APIs must be on
    // the common compile classpath. Each loader gets its own build at runtime.
    commonCompileOnly("dev.isxander:yet-another-config-lib:${prop("deps.yacl")}-fabric")
    fabricImplementation("dev.isxander:yet-another-config-lib:${prop("deps.yacl")}-fabric")
    neoforgeImplementation("dev.isxander:yet-another-config-lib:${prop("deps.yacl")}-neoforge")

    commonCompileOnly("com.mrbysco.armorposer:ArmorPoser-fabric-${prop("deps.armorposer")}")
    fabricImplementation("com.mrbysco.armorposer:ArmorPoser-fabric-${prop("deps.armorposer")}")
    neoforgeImplementation("com.mrbysco.armorposer:ArmorPoser-neoforge-${prop("deps.armorposer")}")
}

manifests {
    val common = manifest {
        modId = prop("mod.id")
        version = prop("mod.version")
        displayName = prop("mod.name")
        description = prop("mod.description")
        authors = listOf(prop("mod.author"))
        homepage = "https://github.com/Danrus1100/PlayerArmorStand"
        sourcesUrl = "https://github.com/Danrus1100/PlayerArmorStand"
        issueTrackerUrl = "https://discord.com/invite/sBpHZUBebQ"
        licenses = listOf("MIT")
        iconPath = "assets/pas/icon.png"

        dependency("minecraft", DependencyType.REQUIRED, "[$minecraftVersion,${prop("deps.mc.max")})")

        mixin("pas.mixins.json", Side.CLIENT)
        mixin("pas.armorposer.mixins.json", Side.CLIENT)
    }

    fabricModJson(sourceSets.fabric.get()) {
        from(common)

        client()
        entrypoint("main", "com.danrus.pas.loaders.fabric.FabricEntrypoint")
        entrypoint("modmenu", "com.danrus.pas.config.ModMenuIntegration")

        dependency("fabricloader", DependencyType.REQUIRED, "[${prop("deps.fabric.min")},)")
        dependency("fabric-api", DependencyType.REQUIRED, "[0,)")
    }

    neoForgeModsToml(sourceSets.neoforge.get()) {
        from(common)

        modLoader = "javafml"
        loaderVersion = "[4,)"
    }
}

// modstitch-manifests 0.1.5 has no displayTest option. PAS is client-only,
// so NeoForge must not require it on the server.
tasks.named("generateNeoforgeNeoForgeModsToml") {
    doLast {
        outputs.files.files
            .filter { it.name == "neoforge.mods.toml" }
            .forEach { file ->
                val text = file.readText()
                if (!text.contains("displayTest")) {
                    // 0.1.5 also still writes the logoFile property NeoForge deprecated.
                    file.writeText(
                        text.replace("logoFile =", "iconFile =").replace(Regex("""mods = \[\{.*}]""")) { match ->
                            match.value.removeSuffix("}]") + ", displayTest = 'IGNORE_ALL_VERSION'}]"
                        }
                    )
                }
            }
    }
}

publishMods {
    val modrinthToken = findProperty("modrinth-token")
    val curseforgeToken = findProperty("curseforge-token")
    val discordWebhookDR = findProperty("discord-webhook")
    val discordWebhookFrame = findProperty("discord-webhook-frame")
    val discordWebhookDry = findProperty("discord-webhook-dry")

    dryRun = gitBranchName != "main"

    type = STABLE

    file.set(tasks.named<Jar>("universalJar").flatMap { it.archiveFile })
    additionalFiles.from(tasks.named<Jar>("universalSourcesJar").flatMap { it.archiveFile })

    changelog = rootProject.file("CHANGELOG.md").readText()

    val loaders = prop("pub.target.platforms").split(' ')
    loaders.forEach(modLoaders::add)
    displayName = "Player Armor Stands ${prop("mod.version")} for $minecraftVersion"
    version = artifactVersion

    val targets = prop("pub.target.versions").split(' ')
    modrinth {
        projectId = prop("publish.modrinth")
        accessToken = modrinthToken.toString()
        environment = ModrinthEnvironment.CLIENT_ONLY
        targets.forEach(minecraftVersions::add)
        // The jar is shared by both loaders, so Fabric API can't be a hard requirement here.
        requires("yacl")
        optional("fabric-api", "modmenu")
    }

    curseforge {
        projectId = prop("publish.curseforge")
        accessToken = curseforgeToken.toString()
        projectSlug = prop("pub.slug")
        client = true
        server = false
        targets.forEach(minecraftVersions::add)
        requires("yacl")
        optional("fabric-api", "modmenu")
    }

    discord("DR freak mods announcement") {
        webhookUrl = discordWebhookDR.toString()
        dryRunWebhookUrl = discordWebhookDry.toString()

        username = prop("mod.name")
        avatarUrl = "https://github.com/Danrus1100/PlayerArmorStand/blob/main/src/main/resources/assets/pas/icon.png?raw=true"

        content = changelog.map {
            "# " + prop("mod.version") + " version here! \n\n" +
                rootProject.file("CHANGELOG.md").readText() + "\n\n<@&1388295587866083338>"
        }
    }

//    discord("Frame Server announcement") {
//        webhookUrl = discordWebhookFrame.toString()
//        dryRunWebhookUrl = discordWebhookDry.toString()
//
//        username = prop("mod.name")
//        avatarUrl = "https://github.com/Danrus1100/PlayerArmorStand/blob/main/src/main/resources/assets/pas/icon.png?raw=true"
//
//        content = changelog.map {
//            "# Вышла версия " + prop("mod.version") + "! \n\n" +
//                rootProject.file("CHANGELOG_RU.md").readText() + "\n\n<@&1406626250520400092>"
//        }
//    }
}
