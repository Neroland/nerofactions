import dev.kikugie.stonecutter.build.StonecutterBuildExtension

// neoforge: full NeoForge userdev via ModDevGradle. Shares the common module's
// source directly (single copy -> no drift).
//
// 26.2 note: until NeoForge 26.2 is on the public Maven, self-build the 26.2.x
// branch (`./gradlew :neoforge:publishToMavenLocal`) and set neo_version_26.2 to
// the version it prints — mavenLocal() below resolves it.

plugins {
    id("net.neoforged.moddev")
    id("maven-publish")
}

val stonecutter = extensions.getByType<StonecutterBuildExtension>()
fun rootProp(name: String): String = rootProject.property(name).toString()
fun prop(name: String): String? = findProperty(name)?.toString()?.takeIf { it.isNotEmpty() }

// MC version comes from the Stonecutter node (e.g. :neoforge:26.1.2), not a global property.
val mc: String = stonecutter.current.version
val preComponents = stonecutter.eval(mc, "<1.20.5")
val spaceApiMc = (findProperty("nerospace_mc_neoforge_$mc") ?: findProperty("nerospace_mc_$mc")
    ?: (if (!preComponents && mc.startsWith("1.20.")) "1.21.1" else mc)).toString()
val economyApiMc = (findProperty("neroeconomy_mc_neoforge_$mc") ?: findProperty("neroeconomy_mc_$mc")
    ?: (if (!preComponents && mc.startsWith("1.20.")) "1.21.1" else mc)).toString()
val neoVersion = prop("neo_version_$mc")
val jeiVersion = prop("jei_version_$mc")
val emiFile = prop("emi_file_neoforge_$mc")
val nerolandcoreVersion = rootProp("nerolandcore_version")
// Minecraft range: 1.21.x cells are bounded to their API line (gradle.properties); 26.x keep [mc,).
val mcCeiling = prop("mc_ceiling_$mc")
val mcFloor = prop("mc_floor_$mc") ?: mc

// This node's projectDir is <loader>/versions/<v>; the authoritative loader source +
// templates live in the BRANCH root (neoforge/). Resolve branch-root paths via the parent.
val branchDir = project.parent!!.projectDir

// Distinct, descriptive jar name per cell (the node project is named after the MC version, so the
// default jar would be "<mc>-<version>.jar" and COLLIDE with the fabric cell of the same version).
base { archivesName = "nerofactions-neoforge-$mc" }

// Publish this cell's jar as a Maven artifact so other Nero mods can declare NeroFactions a dependency:
// `za.co.neroland.nerofactions:nerofactions-neoforge-<mc>:<version>`. Mirrors Neroland Core's publishing setup.
// `./gradlew publishToMavenLocal` installs all nine cells locally for dev. Dependency-free POM on purpose.
publishing {
    publications {
        register<MavenPublication>("mod") {
            groupId = rootProp("mod_group_id")
            artifactId = "nerofactions-neoforge-$mc"
            version = rootProp("mod_version")
            artifact(tasks.named("jar"))
        }
    }
    // Remote target so a fresh CI runner / clone (empty ~/.m2) can resolve NeroFactions — GitHub Packages
    // Maven for the NeroFactions repo. `publishToMavenLocal` still works for local dev; `publish` (or
    // publishModPublicationToGitHubPackagesRepository) pushes here. Auth: gradle props gpr.user/gpr.key,
    // else env GITHUB_ACTOR/GITHUB_TOKEN (both present in GitHub Actions). Lazy getOrNull() means a
    // build that doesn't touch this repo (e.g. a contributor with no token) won't fail at configuration.
    // Privacy (POPIA/GDPR): publishes only build artifacts + version strings, no personal data.
    repositories {
        maven {
            name = "GitHubPackages"
            url = uri("https://maven.pkg.github.com/Neroland/nerofactions")
            credentials {
                username = providers.gradleProperty("gpr.user").orElse(providers.environmentVariable("GITHUB_ACTOR")).orNull
                password = providers.gradleProperty("gpr.key").orElse(providers.environmentVariable("GITHUB_TOKEN")).orNull
            }
        }
    }
}

repositories {
    mavenLocal() // resolves a self-built NeoForge 26.2 until the official jar drops
}

// Pull in the shared common source + resources.
sourceSets.main.get().java.srcDir(rootProject.extra["commonJava"]!!)
sourceSets.main.get().resources.srcDir(rootProject.extra["commonResources"]!!)

// Plain-JVM unit tests (JUnit 5, no game bootstrap). The shared tests live in
// common/src/test/java but — since `common` is not a Gradle project (see settings.gradle.kts) —
// they are WIRED here, in the neoforge nodes only: ModDevGradle cleanly exposes the modding
// classpath to extra source sets via addModdingDependenciesTo (below), which Loom/ForgeGradle
// have no equivalent for. Run with `gradlew :neoforge:<mc>:test`; `build`/`check` runs them
// automatically. (Same pattern as ../neroland-core.)
sourceSets.test.get().java.srcDir("${rootProject.projectDir}/common/src/test/java")

dependencies {
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.named<Test>("test") {
    useJUnitPlatform()
    // Minecraft 1.20.2's registries refuse to initialise without a game bootstrap, which these plain-JVM tests
    // do not run. The suites that build registry keys run on every other cell.
    if (mc == "1.20.2") {
        filter {
            excludeTestsMatching("za.co.neroland.nerofactions.content.faction.terraformingauthority.AtmosphereProcessorTest")
            excludeTestsMatching("za.co.neroland.nerofactions.cosmetics.FactionBannersTest")
            excludeTestsMatching("za.co.neroland.nerofactions.map.FactionsMapLayersTest")
            excludeTestsMatching("za.co.neroland.nerofactions.content.faction.GearSetBonusesTest")
            excludeTestsMatching("za.co.neroland.nerofactions.content.faction.spaceguild.NavigationBeaconTest")
            excludeTestsMatching("za.co.neroland.nerofactions.data.NeroFactionsErasureConformanceTest")
            excludeTestsMatching("za.co.neroland.nerofactions.data.RetentionSweepTest")
        }
    }
}

dependencies {
    // Neroland Core — REQUIRED shared foundation (config schema, reputation, data erasure,
    // progression gates, threshold events, link SPI). Core ships as its own mod and loads BEFORE
    // NeroFactions (see neoforge.mods.toml, ordering = AFTER); it is never bundled.
    implementation("za.co.neroland.nerolandcore:nerolandcore-neoforge-$mc:$nerolandcoreVersion")

    // Sentry SDK embedded via NeoForge JarJar so players need no extra download (JarJar dedupes if
    // another mod also ships Sentry). Adds it to the compile classpath AND the mod jar.
    "jarJar"(implementation("io.sentry:sentry:8.64.0")!!)

    // JEI (optional recipe-viewer compat; the compat/jei plugin loads only when JEI is present). The API
    // is compile-time; the full NeoForge artifact is runtime-only (dev/test) so it is never published as a
    // hard dependency. Per-MC-version via jei_version_<mc> (BlameJared maven, inherited from the root).
    if (jeiVersion != null) {
        compileOnly("mezz.jei:jei-$mc-common-api:$jeiVersion")
        compileOnly("mezz.jei:jei-$mc-neoforge-api:$jeiVersion")
        runtimeOnly("mezz.jei:jei-$mc-neoforge:$jeiVersion")
    }

    // EMI (optional recipe-viewer compat). EMI ships one jar per loader with its API inside, so compile
    // against the whole jar; it is never published as a dependency. The dev client loads it only with
    // -PwithEmi, so default runs keep the plain JEI setup.
    if (emiFile != null) {
        compileOnly("curse.maven:emi-unofficial-port-unstable-1544558:$emiFile")
        if (project.hasProperty("withEmi")) {
            runtimeOnly("curse.maven:emi-unofficial-port-unstable-1544558:$emiFile")
        }
    }

    // NeroEconomy — OPTIONAL sibling, compile-time only (the price-modifier bridge, faction
    // treasuries, sale reputation and the terminal's credit counter). compileOnly + a single runtime
    // isModLoaded("neroeconomy") guard is the ecosystem rule for soft integrations (no reflection):
    // integration/economy/EconomyIntegration is the only class importing za.co.neroland.neroeconomy
    // types and is never classloaded when the mod is absent. The loader metadata names it as optional
    // only, and nothing of NeroEconomy ships in this jar. Resolved from mavenLocal() or NeroEconomy's
    // GitHub Packages repo (declared in stonecutter.gradle.kts only when credentials are present).
    compileOnly("za.co.neroland.neroeconomy:neroeconomy-neoforge-$economyApiMc:${rootProp("neroeconomy_version")}")
    compileOnly("za.co.neroland.nerospace:nerospace-neoforge-$spaceApiMc:${rootProp("nerospace_version")}")
}

// Expand neoforge.mods.toml from src/main/templates into a generated resources dir
// (same pattern as the repo-root build). The template is NOT under src/main/resources,
// so the IDE never copies a RAW (token-laden) mods.toml into bin/main;
// neoForge.ideSyncTask runs this on IDE sync so bin/main gets the EXPANDED manifest
// and Run & Debug works — values stay dynamic (from gradle.properties).
val generateModMetadata = tasks.register<ProcessResources>("generateModMetadata") {
    val props = mapOf(
        "mod_id" to rootProp("mod_id"),
        "mod_version" to rootProp("mod_version"),
        "mod_name" to rootProp("mod_name"),
        "mod_authors" to rootProp("mod_authors"),
        "mod_license" to rootProp("mod_license"),
        "minecraft_version_range" to (if (mcCeiling != null) "[$mcFloor,$mcCeiling)" else "[$mc,)"),
        // Floor at the compiled Core version: a too-old Core would be missing APIs NeroFactions
        // links against, which surfaces as a NoSuchMethodError deep in gameplay instead of a clean
        // "update Neroland Core" loader message.
        "nerolandcore_version_range" to "[$nerolandcoreVersion,2.0)",
    )
    inputs.properties(props)
    expand(props)
    from("$branchDir/src/main/templates")
    if (stonecutter.eval(mc, "<1.20.5")) {
        filesMatching("META-INF/neoforge.mods.toml") {
            name = "mods.toml"
            filter { line: String -> line.replace("type = \"required\"", "mandatory = true")
                                 .replace("type = \"optional\"", "mandatory = false") }
            // NeoForge before 20.4 has no [[mixins]] table: the config is declared in the jar manifest instead.
            if (stonecutter.eval(mc, "<1.20.4")) {
                filter { line: String -> if (line == "[[mixins]]" || line == "config = \"nerofactions-common.mixins.json\"") "" else line }
            }
        }
    }
    into(layout.buildDirectory.dir("generated/sources/modMetadata"))
}
sourceSets.main.get().resources.srcDir(generateModMetadata)

if (stonecutter.eval(mc, "<1.20.4")) {
    tasks.named<Jar>("jar") {
        manifest.attributes(mapOf("MixinConfigs" to "nerofactions-common.mixins.json"))
    }
}

// These NeoForge POMs (20.2, 20.3, 20.5) predate the ModDevGradle variants. The original userdev jar supplies
// the game patches and the original POM supplies dependencies for the compile and test classpaths.
if (mc in listOf("1.20.2", "1.20.3", "1.20.5")) {
    dependencies.components.withModule("net.neoforged:neoforge") {
        val details = this
        if (details.id.version == neoVersion) {
            details.withVariant("sources") {
                withDependencies { clear() }
            }
            details.addVariant("legacyModDevBundle") {
                withCapabilities { addCapability("net.neoforged", "neoforge-moddev-bundle", neoVersion!!) }
                withFiles { addFile("neoforge-$neoVersion-userdev.jar") }
            }
            listOf("compile", "runtime").forEach { pomVariant ->
                details.addVariant("legacyModDev-$pomVariant", pomVariant) {
                    withCapabilities {
                        removeCapability("net.neoforged", "neoforge")
                        addCapability("net.neoforged", "neoforge-dependencies", neoVersion!!)
                    }
                    withFiles { removeAllFiles() }
                }
            }
        }
    }
}

neoForge {
    // setVersion (NOT `version =`, which would set the Gradle project's version in Kotlin).
    setVersion(neoVersion)
    ideSyncTask(generateModMetadata)

    // Give the unit-test source set the same (de-obfuscated) Minecraft + NeoForge classpath as
    // main, so tests can construct game-typed objects without a running server.
    addModdingDependenciesTo(sourceSets.test.get())

    val at = rootProject.file("common/src/main/resources/META-INF/accesstransformer.cfg")
    if (at.exists()) {
        accessTransformers.from(at.absolutePath)
    }

    runs {
        register("client") {
            client()
            gameDirectory.set(file("runs/client"))
        }
        register("server") {
            server()
            gameDirectory.set(file("runs/server"))
        }

        // Stop ModDevGradle from (re)generating absolute, machine-specific
        // "neoforge - Client/Server" entries into multiloader/.vscode/launch.json
        // on every Gradle/IDE sync. The committed relative configs
        // (${workspaceFolder} + preLaunchTask) are the source of truth.
        // Mirrors the root build's runs.configureEach { disableIdeRun() }.
        configureEach {
            disableIdeRun()
            // ModDevGradle run tasks IGNORE Gradle's `--debug-jvm` (unlike Fabric Loom), so VS Code
            // can't attach. Opt-in JDWP agent instead: the 'ML: Debug NeoForge ...' tasks pass
            // `-PnerofactionsDebug`, which makes the game JVM suspend listening on :5005 so the matching
            // 'Debug: NeoForge ...' attach config can connect. No effect on normal runs/builds.
            if (project.hasProperty("nerofactionsDebug")) {
                jvmArguments.add("-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=*:5005")
            }
        }
    }

    mods {
        register(rootProp("mod_id")) {
            sourceSet(sourceSets.main.get())
        }
    }
}

// ecjCheck: run the Eclipse compiler (the SAME analyzer VS Code's Java extension uses) over the shared
// common + neoforge main sources, with the repo-root tools/ecj.prefs mirroring the IDE's diagnostic
// settings. Surfaces Problems-panel diagnostics (null analysis, unused members, unnecessary
// suppressions, ...) from the command line / gradle MCP. Warnings are reported in the log; the task only
// FAILS on real errors. The NeoForge module is analysed because its compile classpath resolves the full
// vanilla + NeoForge API (common alone is raw vanilla and won't resolve loader-facing references), and
// its main sourceSet already includes the common sources (srcDir above). Mirrors the repo-root ecjCheck.
val ecj by configurations.creating
dependencies {
    ecj("org.eclipse.jdt:ecj:+")
}
tasks.register<JavaExec>("ecjCheck") {
    group = "verification"
    description = "Run the Eclipse (IDE) analyzer over common + neoforge main sources and report its diagnostics."
    notCompatibleWithConfigurationCache("assembles the analysis classpath at execution time")
    dependsOn(tasks.named("compileJava"))
    classpath = ecj
    mainClass = "org.eclipse.jdt.internal.compiler.batch.Main"
    val exec = this
    doFirst {
        val main = sourceSets.main.get()
        val analysisCp = (main.compileClasspath.files + main.output.files)
                .filter { it.exists() }
                .joinToString(File.pathSeparator)
        val srcDirs = main.java.srcDirs.filter { it.exists() }.map { it.absolutePath }
        exec.args = listOf(
                "--release", "${project.extra["javaRelease"]}",
                "-proc:none",
                "-d", "none",
                "-properties", rootProject.file("tools/ecj.prefs").absolutePath,
                // No '-warn:' override — tools/ecj.prefs is the single source of truth for severities.
                // A CLI -warn:+token forces a category ON regardless of the prefs `ignore`, so the
                // framework-interop nullness categories would re-appear. nullanalysis=enabled in the
                // prefs already turns annotation-based analysis on for the genuine categories.
                "-annotationpath", "CLASSPATH",
                "-classpath", analysisCp,
        ) + srcDirs
    }
}
