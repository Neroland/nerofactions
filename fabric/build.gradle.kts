import za.co.neroland.gradle.nerolandNode

// A Fabric node (:fabric:<mc>). The shared setup is za.co.neroland.fabric; this adds what NeroFactions needs.
plugins {
    id("za.co.neroland.fabric")
}

val node = nerolandNode

// Optional integrations, compiled against their published API jars and never bundled.
node.siblingCompileOnly("neroeconomy", rootProject.property("neroeconomy_version").toString())
node.siblingCompileOnly("nerospace", rootProject.property("nerospace_version").toString())
