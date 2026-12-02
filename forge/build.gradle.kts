import za.co.neroland.gradle.nerolandNode

// A Forge node (:forge:<mc>). The shared setup is za.co.neroland.forge; this adds what NeroFactions needs.
plugins {
    id("za.co.neroland.forge")
}

val node = nerolandNode

// Optional integrations, compiled against their published API jars and never bundled.
node.siblingCompileOnly("neroeconomy", rootProject.property("neroeconomy_version").toString())
node.siblingCompileOnly("nerospace", rootProject.property("nerospace_version").toString())
