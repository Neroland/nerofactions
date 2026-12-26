import dev.kikugie.stonecutter.build.StonecutterBuildExtension
import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import java.io.File

// Stonecutter controller: the root project's build script (Stonecutter repoints rootProject.buildFileName here).
// The shared node configuration (Java release per line, repositories, common/ processing and renames, resource
// overlays, 1.20.x datapack and pack.mcmeta rewrites, Eclipse projects) is za.co.neroland.controller; this file
// holds what NeroFactions does differently.
plugins {
    id("za.co.neroland.controller")
}

// The version checked out in the IDE / used by a plain `build`. Switch with the generated
// `stonecutterSwitchTo<v>` tasks (or the IDE button). A string LITERAL: Stonecutter rewrites it in place on switch.
stonecutter active "26.4.1"

neroland {
    dependsOnCore = true
    siblings("neroeconomy", "nerospace")
    // NeoForge mods.toml uses `mandatory` below 1.20.5.
    legacyDependencyBelow = "1.20.5"
    forgeJarJarMetadataSplit = false
    fabricLegacyAccessWidener = { "legacy.accesswidener" }
    // Gated recipes wrap a vanilla recipe, so the legacy recipe rewrite below also converts the inner one.
    legacyRecipes { enabled = false }
    // No loot table uses match_tool, so the 1.20.x loot rewrite is off (it would only re-format the files).
    legacyLootMatchTool = false
    syncModels = false
    genAssetsScripts = emptyList()

    // Mechanical renames for older lines, applied after Neroland Core's baseline.
    rename("1.20.5", """(GearSetBonuses\.\w+)\.amount\(\)""", "\$1.getAmount()")
    rename("1.20.5", """recipe\.getResultItem\(player\.registryAccess\(\)\)""", "recipe.getResultItem(player.level().registryAccess())")
    rename("1.20.5", """boolean isCorrectToolForDrops\(ItemStack stack, BlockState state\)""", "boolean isCorrectToolForDrops(BlockState state)")
    rename("1.20.5", """tool\.isCorrectToolForDrops\(tool\.getDefaultInstance\(\), state\)""", "tool.isCorrectToolForDrops(state)")
    rename("1.20.5", """\.validate\((value|faction) -> ([\s\S]*?)\)\)(?=[.;])""", ".comapFlatMap(\$1 -> \$2), java.util.function.Function.identity())")
    rename("1.20.5", """JigsawStructure\.CODEC\.codec\(\)""", "JigsawStructure.CODEC")
    rename("1.20.5", """super\(Tiers\.DIAMOND, properties\.attributes\(createAttributes\(Tiers\.DIAMOND, 1\.0F, -2\.8F\)\)\);""", "super(Tiers.DIAMOND, 1, -2.8F, properties);")
    rename("1.20.5", """super\(Tiers\.IRON, properties\.attributes\(createAttributes\(Tiers\.IRON, 3, -2\.4F\)\)\);""", "super(Tiers.IRON, 3, -2.4F, properties);")
    rename("1.20.5", """super\(net\.minecraft\.world\.item\.Tiers\.IRON,\s*properties\.attributes\(createAttributes\(net\.minecraft\.world\.item\.Tiers\.IRON, 1\.5F, -3\)\)\);""", "super(net.minecraft.world.item.Tiers.IRON, 1.5F, -3, properties);")
    rename("1.20.5", """player\.canInteractWithBlock\(pos, 0\.0D\)""", "(player.getEyePosition().distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos)) <= (player.isCreative() ? 25.0D : 20.25D))")
    rename("1.20.5", """protected (net\.minecraft\.world\.level\.block\.RenderShape getRenderShape)\(""", "public \$1(")
    rename("1.20.5", """net\.minecraft\.world\.ContainerHelper\.(saveAllItems|loadAllItems)\(tag, storage\.getItems\(\), registries\)""", "net.minecraft.world.ContainerHelper.\$1(tag, storage.getItems())")
    rename("1.20.5", """\b(matches|candidates)\.getFirst\(\)""", "\$1.get(0)")
    rename("1.20.5", """\.hurtAndBreak\(1, (\w+), (?:net\.minecraft\.world\.entity\.)?EquipmentSlot\.MAINHAND\)""", ".hurtAndBreak(1, \$1, damaged -> damaged.broadcastBreakEvent(net.minecraft.world.InteractionHand.MAIN_HAND))")
    rename("1.20.5", """AttributeModifier\.Operation\.ADD_MULTIPLIED_TOTAL""", "AttributeModifier.Operation.MULTIPLY_TOTAL")
    rename("1.20.5", """AttributeModifier\.Operation\.ADD_VALUE""", "AttributeModifier.Operation.ADDITION")
    rename("1.20.5", """new AttributeModifier\((\w+_ID),""", "new AttributeModifier(java.util.UUID.nameUUIDFromBytes(\$1.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)), \$1.toString(),")
    rename("1.20.5", """attribute\.hasModifier\(modifier\.id\(\)\)""", "attribute.hasModifier(modifier)")
    rename("1.20.5", """attribute\.removeModifier\(modifier\.id\(\)\)""", "attribute.removeModifier(modifier.getId())")
    rename("1.20.5", """\bHolder<MobEffect>""", "MobEffect")
    rename("1.20.5", """(assemble|getResultItem)\((CraftingInput \w+, )?net\.minecraft\.core\.HolderLookup\.Provider """, "\$1(\$2net.minecraft.core.RegistryAccess ")
    rename("1.20.5", """recipe -> recipe instanceof CraftingRecipe crafting""", "recipe -> recipe instanceof CraftingRecipe crafting && !(recipe instanceof GatedRecipe)")
    rename("1.20.5", """(ValueInput|ValueOutput)\.of\(nbt, registryAccess\(\)\)""", "\$1.of(nbt, null)")
    rename("1.20.5", """!([a-zA-Z][\w.()]+)\.getComponentsPatch\(\)\.isEmpty\(\)""", "\$1.hasTag()")
    rename("1.20.5", """([a-zA-Z][\w.()]+)\.getComponentsPatch\(\)\.isEmpty\(\)""", "!\$1.hasTag()")
    rename("1.20.3", """new Arrow\(level\(\), this, new ItemStack\(Items.ARROW\)\)""", "new Arrow(level(), this)")
    rename("1.20.5", """\bItemStack\.isSameItemSameComponents\(""", "ItemStack.isSameItemSameTags(")
    rename("1.20.5", """(ValueInput|ValueOutput)\.of\(tag, this\.registryAccess\(\)\)""", "\$1.of(tag, null)")
    rename("1.20.5", """void saveAdditional\(((?:net\.minecraft\.nbt\.)?CompoundTag \w+), (?:net\.minecraft\.core\.)?HolderLookup\.Provider registries\)""", "void saveAdditional(\$1)")
    rename("1.20.5", """protected void loadAdditional\(((?:net\.minecraft\.nbt\.)?CompoundTag \w+), (?:net\.minecraft\.core\.)?HolderLookup\.Provider registries\)""", "public void load(\$1)")
    rename("1.20.5", """super\.saveAdditional\((\w+), registries\)""", "super.saveAdditional(\$1)")
    rename("1.20.5", """super\.loadAdditional\((\w+), registries\)""", "super.load(\$1)")
    rename("1.20.5", """(ValueInput|ValueOutput)\.of\((\w+), registries\)""", "\$1.of(\$2, null)")
    rename("1.20.5", """CompoundTag getUpdateTag\(HolderLookup\.Provider registries\)""", "CompoundTag getUpdateTag()")
    rename("1.20.5", """super\.getUpdateTag\(registries\)""", "super.getUpdateTag()")
    rename("1.20.5", """saveCustomOnly\(registries\)""", "saveWithoutMetadata()")
    rename("1.20.5", """\bItemStack\.OPTIONAL_CODEC\b""", "ItemStack.CODEC")
    rename("1.20.5", """\bprotected (BlockState rotate|BlockState mirror|void tick(?=\(BlockState)|RenderShape getRenderShape|BlockState updateShape|void onRemove|VoxelShape getShape|float getDestroyProgress|boolean hasAnalogOutputSignal|int getAnalogOutputSignal)\(""", "public \$1(")
    rename("1.20.5", """void defineSynchedData\(SynchedEntityData\.Builder builder\)""", "void defineSynchedData()")
    rename("1.20.5", """super\.defineSynchedData\(builder\);""", "super.defineSynchedData();")
    rename("1.20.5", """\bMath\.clamp\(""", "net.minecraft.util.Mth.clamp(")
    rename("1.20.5", """\.lenientOptionalFieldOf\(("[^"]+"), ([A-Za-z_.]+)\)""", ".optionalFieldOf(\$1, \$2).orElse(\$2)")
    rename("1.20.5", """\bbuilder\.define\(FACTION,""", "this.entityData.define(FACTION,")
    rename("1.20.5", """\.getOrThrow\(\)""", ".result().orElseThrow()")
    rename("1.21", """\bCraftingInput\.EMPTY\b""", "new net.minecraft.world.inventory.TransientCraftingContainer(null, 0, 0)")
    rename("1.21", """import net\.minecraft\.world\.item\.crafting\.CraftingInput;""", "import net.minecraft.world.inventory.CraftingContainer;")
    rename("1.21", """\bCraftingInput\b""", "CraftingContainer")
    rename("1.21", """import net\.minecraft\.world\.item\.crafting\.RecipeInput;""", "import net.minecraft.world.Container;")
    rename("1.21", """net/minecraft/world/item/crafting/RecipeInput""", "net/minecraft/world/Container")
    rename("1.21", """\bRecipeInput\b""", "Container")
    rename("1.21", """new AttributeModifier\(([A-Z_]+_ID),""", "new AttributeModifier(java.util.UUID.nameUUIDFromBytes(\$1.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)), \$1.toString(),")
    rename("1.21", """attribute\.hasModifier\(modifier\.id\(\)\)""", "attribute.hasModifier(modifier)")
    rename("1.21.11", """\bIdentifierArgument\b""", "ResourceLocationArgument")
    rename("1.21.2", """\.setId\(key\)""", "")
    rename("1.21.2", """\.useBlockDescriptionPrefix\(\)""", "")
}

@Suppress("UNCHECKED_CAST")
fun jsonMap(v: Any?): MutableMap<String, Any?> = v as MutableMap<String, Any?>
@Suppress("UNCHECKED_CAST")
fun jsonMapOrNull(v: Any?): MutableMap<String, Any?>? = v as? MutableMap<String, Any?>
fun relPath(root: File, f: File): String = root.toPath().relativize(f.toPath()).toString().replace('\\', '/')

/** Short-form recipe ingredients -> the pre-1.21.2 object form; pre-1.20.5 results. Also the recipe a gated recipe wraps. */
fun writeLegacyRecipes(base: File, outDir: File, legacyResult: Boolean) {
    val slurper = JsonSlurper()
    fun conv(v: Any?): Any? {
        if (v is String) {
            return if (v.startsWith("#")) linkedMapOf("tag" to v.substring(1)) else linkedMapOf("item" to v)
        }
        return if (v is List<*>) v.map { conv(it) } else v
    }
    fun convRecipe(r: MutableMap<String, Any?>) {
        val res = r["result"]
        if (legacyResult && res is Map<*, *> && res["id"] != null) {
            val result = jsonMap(res)
            if (r["type"] in listOf<Any?>("minecraft:smelting", "minecraft:blasting", "minecraft:smoking", "minecraft:campfire_cooking")) {
                r["result"] = result["id"]
            } else {
                result["item"] = result.remove("id")
            }
        }
        val key = r["key"]
        if (key is Map<*, *>) {
            r["key"] = jsonMap(key).mapValuesTo(LinkedHashMap()) { conv(it.value) }
        }
        val ingredients = r["ingredients"]
        if (ingredients is List<*>) {
            r["ingredients"] = ingredients.map { conv(it) }
        }
        listOf("ingredient", "template", "base", "addition").forEach { k ->
            if (r[k] != null) {
                r[k] = conv(r[k])
            }
        }
    }
    val recipePath = Regex("""data/[^/]+/recipe/.+\.json""")
    base.walkTopDown().filter { it.isFile }.forEach { f ->
        val rel = relPath(base, f)
        if (!recipePath.matches(rel)) {
            return@forEach
        }
        val json = jsonMap(slurper.parse(f))
        convRecipe(json)
        // NeroFactions: a nerofactions:gated recipe wraps an ordinary crafting recipe under
        // "recipe"; that inner recipe needs the same rewrite.
        val inner = json["recipe"]
        if (inner is Map<*, *>) {
            convRecipe(jsonMap(inner))
        }
        val dst = File(outDir, rel)
        dst.parentFile.mkdirs()
        dst.writeText(JsonOutput.prettyPrint(JsonOutput.toJson(json)), Charsets.UTF_8)
    }
}

subprojects {
    val isNode = parent?.parent != null
    if (!isNode) {
        return@subprojects
    }

    // 1.20-1.20.4 (Java 17): the Fabric mixin config gains the reach mixins those lines need, and advancement
    // icons and inventory_changed predicates go back to the pre-1.20.5 form.
    if (extra["javaRelease"] == 17) {
        tasks.named<ProcessResources>("processResources") {
            val pr = this
            if (project.parent?.name == "fabric") {
                filesMatching("nerofactions-common.mixins.json") {
                    filter { line: String -> line.replace("\"VoidVestmentsSightMixin\"]",
                            "\"VoidVestmentsSightMixin\", \"LegacyVoidBlockReachMixin\", \"LegacyVoidEntityReachMixin\"]") }
                }
            }
            doLast {
                val slurper = JsonSlurper()
                project.fileTree(pr.destinationDir).matching {
                    include("data/nerofactions/advancements/**/*.json")
                }.forEach { file ->
                    val advancement = jsonMap(slurper.parse(file))
                    val icon = jsonMapOrNull(jsonMapOrNull(advancement["display"])?.get("icon"))
                    if (icon?.get("id") != null) {
                        icon["item"] = icon.remove("id")
                    }
                    jsonMapOrNull(advancement["criteria"])?.values?.forEach { c ->
                        val criterion = jsonMap(c)
                        if (criterion["trigger"] == "minecraft:inventory_changed") {
                            (jsonMap(criterion["conditions"])["items"] as? List<*>)?.forEach { p ->
                                val predicate = jsonMap(p)
                                if (predicate["items"] is String) {
                                    val item = predicate.remove("items") as String
                                    if (item.startsWith("#")) {
                                        predicate["tag"] = item.substring(1)
                                    } else {
                                        predicate["items"] = listOf(item)
                                    }
                                }
                            }
                        }
                    }
                    file.writeText(JsonOutput.toJson(advancement), Charsets.UTF_8)
                }
            }
        }
    }

    afterEvaluate {
        val node = this
        val sc = node.extensions.getByType<StonecutterBuildExtension>()
        // Worn armour layers: 1.21.4 reads equipment models from assets/<ns>/equipment/, but 1.21.2 and 1.21.3
        // read the same JSON from assets/<ns>/models/equipment/. Move the files there for those two lines
        // instead of keeping a second copy.
        if (sc.eval(sc.current.version, ">=1.21.2 <1.21.4")) {
            node.tasks.named<ProcessResources>("processResources") {
                filesMatching("assets/*/equipment/*.json") {
                    path = path.replace("/equipment/", "/models/equipment/")
                }
            }
        }
        // Recipe ingredients: 1.21.2 made a bare item id / "#tag" string a valid ingredient, and the source
        // recipes use that short form. For older nodes, rewrite every data/*/recipe/*.json to the
        // {"item": ..} / {"tag": ..} object form at build time (same files, overlaid last so they win).
        if (sc.eval(sc.current.version, "<1.21.2")) {
            val base = rootProject.file("common/src/main/resources").canonicalFile
            val outDir = node.file("build/generated/legacy-recipes")
            val legacyRecipes = node.tasks.register("legacyRecipes") {
                group = "stonecutter"
                description = "Rewrites short-form recipe ingredients to the pre-1.21.2 object form."
                inputs.dir(base)
                outputs.dir(outDir)
                doLast {
                    node.delete(outDir)
                    writeLegacyRecipes(base, outDir, sc.eval(sc.current.version, "<1.20.5"))
                }
            }
            node.the<SourceSetContainer>()["main"].resources.srcDir(node.files(outDir).builtBy(legacyRecipes))
            node.tasks.named<ProcessResources>("processResources") {
                duplicatesStrategy = DuplicatesStrategy.INCLUDE
            }
        }
    }
}
