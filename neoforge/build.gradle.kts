import za.co.neroland.gradle.nerolandNode

// A NeoForge node (:neoforge:<mc>). The shared setup is za.co.neroland.neoforge; this adds what NeroFactions needs.
plugins {
    id("za.co.neroland.neoforge")
}

val node = nerolandNode

// Optional integrations, compiled against their published API jars and never bundled.
node.siblingCompileOnly("neroeconomy", rootProject.property("neroeconomy_version").toString())
node.siblingCompileOnly("nerospace", rootProject.property("nerospace_version").toString())

if (node.mc == "1.20.2") {
    // Minecraft 1.20.2's registries refuse to initialise without a game bootstrap, which these plain-JVM tests
    // do not run. The suites that build registry keys run on every other cell.
    tasks.named<Test>("test") {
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
