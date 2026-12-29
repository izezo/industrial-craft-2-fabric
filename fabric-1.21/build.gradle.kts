import groovy.json.JsonOutput
import groovy.json.JsonSlurper

plugins {
    id("net.fabricmc.fabric-loom-remap")
    id("java-library")
}

val mcVersion = property("minecraft_version").toString()
val mcRange = property("mc_range").toString()
val yarnMappings = property("yarn_mappings").toString()
val loaderVersion = property("loader_version").toString()
val fabricVersion = property("fabric_version").toString()
val fapiMin = property("fapi_min").toString()
val reiVersion = property("rei_version").toString()
val archVersion = property("arch_version").toString()
val clothConfigVersion = property("cloth_config_version").toString()
val jadeVersion = property("jade_version").toString()
val modmenuVersion = property("modmenu_version").toString()
val jeiVersion = property("jei_version").toString()
val hasJei = property("has_jei").toString() == "true"

val modVer = (findProperty("releaseVersion") ?: property("mod_version")).toString()
group = "com.ic2port"
version = modVer

base {
    archivesName.set("ic2port-fabric-$mcVersion")
}

stonecutter {
    constants["has_jei"] = hasJei
    replacements.string(eval(current.version, ">=1.21.2")) {
        replace("net.minecraft.state.property.DirectionProperty", "net.minecraft.state.property.EnumProperty")
        replace("DirectionProperty ", "EnumProperty<Direction> ")
        replace("net.minecraft.util.ItemActionResult", "net.minecraft.util.ActionResult /* item-res */")
        replace("PASS_TO_DEFAULT_BLOCK_INTERACTION", "PASS_TO_DEFAULT_BLOCK_ACTION")
        replace("SKIP_DEFAULT_BLOCK_INTERACTION", "PASS /* skip-default */")
        replace("ItemActionResult", "ActionResult")
        replace("net.minecraft.util.UseAction", "net.minecraft.item.consume.UseAction")
        replace("net.minecraft.loot.context.LootContextParameterSet", "net.minecraft.loot.context.LootWorldContext")
        replace("LootContextParameterSet", "LootWorldContext")
        replace("import net.minecraft.recipe.SpecialRecipeSerializer;", "/* removed 1.21.2 */")
        replace("new SpecialRecipeSerializer<>(", "new SpecialCraftingRecipe.SpecialRecipeSerializer<>(")
        replace("TypedActionResult<ItemStack>", "net.minecraft.util.ActionResult /* typed-res */")
        replace("TypedActionResult.success(", "com.ic2port.fabric.v121.util.Res121.success(")
        replace("TypedActionResult.pass(", "com.ic2port.fabric.v121.util.Res121.pass(")
        replace("TypedActionResult.fail(", "com.ic2port.fabric.v121.util.Res121.fail(")
        replace("TypedActionResult.consume(", "com.ic2port.fabric.v121.util.Res121.consume(")
        replace("import net.minecraft.util.TypedActionResult;", "/* removed 1.21.2-tar */")
        replace(".getTopY()", ".getTopYInclusive()")
        replace(".getPrecipitation(pos)", ".getPrecipitation(pos, world.getSeaLevel())")
        replace(".getPrecipitation(pos.up())", ".getPrecipitation(pos.up(), world.getSeaLevel())")
        replace(".getPrecipitation(p)", ".getPrecipitation(p, world.getSeaLevel())")
        replace("Registries.BLOCK.getReadOnlyWrapper()", "Registries.BLOCK")
        replace(".isOpaqueFullCube(world, renderCheckPos)", ".isOpaqueFullCube() /* rcp */")
        replace(".isOpaqueFullCube(world, check)", ".isOpaqueFullCube() /* chk */")
        replace(".isOpaqueFullCube(world, hubFront)", ".isOpaqueFullCube() /* hfr */")
        replace(".isOpaqueFullCube(world, checkPos)", ".isOpaqueFullCube() /* cpos */")
        replace(".isOpaqueFullCube(world, pos)", ".isOpaqueFullCube() /* pos */")
        replace("EntityAttributes.GENERIC_", "EntityAttributes.")
        replace("EntityAttributes.PLAYER_SUBMERGED_MINING_SPEED", "EntityAttributes.SUBMERGED_MINING_SPEED")
        replace(".encodeAllowEmpty(", ".toNbtAllowEmpty(")
        replace(".isFallFlying()", ".isGliding()")
        replace(".getSize()", ".size()")
        replace(".getRemainder(", ".getRecipeRemainders(")
        replace(".getEntityTranslucentCull(", ".getEntityTranslucent(")
        replace(".canSetBlock(", ".isInBuildLimit(")
        replace(".getOptionalWrapper(", ".getOptional(")
    }
    replacements.string(eval(current.version, ">=1.21.4")) {
        replace("PacketCodecs.BOOL", "PacketCodecs.BOOLEAN")
        replace("PlayerScreenHandler.BLOCK_ATLAS_TEXTURE", "net.minecraft.client.texture.SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE")
        replace("FoliageColors.getBirchColor()", "FoliageColors.BIRCH")
        replace(".asRotation()", ".getPositiveHorizontalDegrees()")
    }
    replacements.string(eval(current.version, ">=1.21.5")) {
        replace(".canPlayerModifyAt(", ".canEntityModifyAt(")
        replace("import net.minecraft.item.ArmorItem;", "/* removed 1.21.5-armor */")
        replace("import net.minecraft.item.SwordItem;", "/* removed 1.21.5-sword */")
        replace("import net.minecraft.item.PickaxeItem;", "/* removed 1.21.5-pick */")
        replace(".getInventory().main", ".getInventory().getMainStacks()")
        replace("Direction.byId(", "Direction.byIndex(")
        replace("new PlayerInventory(null)", "new PlayerInventory(null, new net.minecraft.entity.EntityEquipment())")
        replace("RecipeType<?>", "mezz.jei.api.recipe.types.IRecipeType<?>")
    }
    replacements.regex(eval(current.version, ">=1.21.2")) {
        replace(
            "\\.dropItem\\(((?:[^,()]|\\((?:[^()]|\\([^()]*\\))*\\))+),\\s*false\\)",
            ".dropItem($1, false, false)",
            "\\.dropItem\\(((?:[^,()]|\\((?:[^()]|\\([^()]*\\))*\\))+),\\s*false,\\s*false\\)",
            ".dropItem($1, false)"
        )
    }
    replacements.regex(eval(current.version, ">=1.21.5")) {
        replace(
            "([A-Za-z0-9_$]+(?:\\([^()]*\\))?(?:\\.[A-Za-z0-9_$]+(?:\\([^()]*\\))?)*)\\.getFireworkColor\\(\\)",
            "($1.getEntityColor() & 0xFFFFFF)",
            "\\(([A-Za-z0-9_$]+(?:\\([^()]*\\))?(?:\\.[A-Za-z0-9_$]+(?:\\([^()]*\\))?)*)\\.getEntityColor\\(\\)\\s*&\\s*0xFFFFFF\\)",
            "$1.getFireworkColor()"
        )
    }
    replacements.string(eval(current.version, ">=1.21.9")) {
        replace(".isClient", ".isClient()")
    }
}

val isSelfTest = findProperty("ic2portSelfTest") == "true" ||
    findProperty("ic2portFuzzTest") == "true" ||
    findProperty("ic2portPerfBench") == "true"
val isClientSelfTest = findProperty("ic2portClientSelfTest") == "true"

if (isSelfTest || isClientSelfTest) {
    loom {
        runs {
            if (isSelfTest) {
                named("server") {
                    runDir("build/selftest-server")
                }
            }
            if (isClientSelfTest) {
                named("client") {
                    runDir("build/selftest-client")
                }
            }
        }
    }
}

repositories {
    mavenCentral()
    maven { url = uri("https://maven.fabricmc.net/") }
    maven { url = uri("https://maven.shedaniel.me/") }
    maven { url = uri("https://maven.architectury.dev/") }
    maven { url = uri("https://api.modrinth.com/maven") }
    maven { url = uri("https://maven.blamejared.com/") }
    maven { url = uri("https://maven.terraformersmc.com/releases/") }
    maven { url = uri("https://maven.nucleoid.xyz/") }
}

dependencies {
    api(project(":ic2-core"))
    include(project(":ic2-core"))

    minecraft("com.mojang:minecraft:$mcVersion")
    mappings("net.fabricmc:yarn:$yarnMappings:v2")
    modImplementation("net.fabricmc:fabric-loader:$loaderVersion")
    modImplementation("net.fabricmc.fabric-api:fabric-api:$fabricVersion")

    modCompileOnly("maven.modrinth:rei:$reiVersion")
    modCompileOnly("maven.modrinth:architectury-api:$archVersion")
    modCompileOnly("me.shedaniel.cloth:basic-math:0.6.1")
    modCompileOnly("maven.modrinth:jade:$jadeVersion")
    modCompileOnly("com.terraformersmc:modmenu:$modmenuVersion")
    if (hasJei) {
        if (mcVersion == "1.21.1") {
            modCompileOnly("mezz.jei:jei-$mcVersion-common-api-intermediary:$jeiVersion") {
                isTransitive = false
            }
            modCompileOnly("mezz.jei:jei-$mcVersion-fabric-api:$jeiVersion") {
                isTransitive = false
            }
        } else {
            modCompileOnly("mezz.jei:jei-$mcVersion-fabric-api:$jeiVersion")
        }
    }

    val compatMode = findProperty("ic2portTestCompatMods")?.toString() ?: "false"
    val testJei = findProperty("ic2portTestJei")?.toString() == "true" || compatMode == "jei"
    if (compatMode == "true" || compatMode == "rei" || compatMode == "jei") {
        modRuntimeOnly("com.terraformersmc:modmenu:$modmenuVersion") {
            exclude(group = "net.fabricmc", module = "fabric-loader")
            exclude(group = "net.fabricmc.fabric-api")
        }
        // Jade 21.1.6+fabric (latest on Modrinth for 1.21.11) crashes in GuiGraphicsMixin -> DrawContext on startup.
        if (mcVersion != "1.21.11") {
            modRuntimeOnly("maven.modrinth:jade:$jadeVersion") {
                exclude(group = "net.fabricmc", module = "fabric-loader")
                exclude(group = "net.fabricmc.fabric-api")
            }
        }
        // JEI runtime is skipped on 1.21.8 (modCompileOnly still targets jei-1.21.8-fabric-api:24.2.0.6);
        // compat runtime tests fall back to REI until a verified 1.21.8 Fabric JEI runtime jar is pinned.
        if (testJei && hasJei && mcVersion != "1.21.8") {
            modRuntimeOnly("mezz.jei:jei-$mcVersion-fabric:$jeiVersion") {
                isTransitive = false
                exclude(group = "net.fabricmc", module = "fabric-loader")
                exclude(group = "net.fabricmc.fabric-api")
            }
        } else {
            modRuntimeOnly("maven.modrinth:architectury-api:$archVersion") {
                exclude(group = "net.fabricmc", module = "fabric-loader")
                exclude(group = "net.fabricmc.fabric-api")
            }
            modRuntimeOnly("maven.modrinth:cloth-config:$clothConfigVersion") {
                exclude(group = "net.fabricmc", module = "fabric-loader")
                exclude(group = "net.fabricmc.fabric-api")
            }
            modRuntimeOnly("me.shedaniel.cloth:basic-math:0.6.1")
            modRuntimeOnly("maven.modrinth:rei:$reiVersion") {
                exclude(group = "net.fabricmc", module = "fabric-loader")
                exclude(group = "net.fabricmc.fabric-api")
            }
        }
    }
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
    withSourcesJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(21)
}

val generatedDataDir = layout.buildDirectory.dir("generated-data")
val use1212RecipeFormat = stonecutter.eval(stonecutter.current.version, ">=1.21.2")
val use1212Equipment = stonecutter.eval(stonecutter.current.version, ">=1.21.2")
val use1214ItemModels = stonecutter.eval(stonecutter.current.version, ">=1.21.4")
val use1215AdvBackground = stonecutter.eval(stonecutter.current.version, ">=1.21.5")

@Suppress("UNCHECKED_CAST")
fun rewriteTagPredicates(node: Any?): Boolean {
    var changed = false
    when (node) {
        is MutableMap<*, *> -> {
            val map = node as MutableMap<String, Any?>
            if (map.containsKey("tag") && map["tag"] is String && !map.containsKey("items")) {
                val tagVal = map.remove("tag") as String
                map["items"] = "#$tagVal"
                changed = true
            }
            for (v in map.values.toList()) {
                if (rewriteTagPredicates(v)) changed = true
            }
        }
        is MutableList<*> -> {
            for (v in node) {
                if (rewriteTagPredicates(v)) changed = true
            }
        }
    }
    return changed
}

@Suppress("UNCHECKED_CAST")
fun rewriteLootPredicates(node: Any?): Boolean {
    var changed = false
    when (node) {
        is MutableMap<*, *> -> {
            val map = node as MutableMap<String, Any?>
            val pred = map["predicate"]
            if (pred is MutableMap<*, *>) {
                val pmap = pred as MutableMap<String, Any?>
                if (pmap.containsKey("enchantments") && pmap["enchantments"] is List<*>) {
                    val ench = pmap.remove("enchantments") as List<*>
                    for (entry in ench) {
                        if (entry is MutableMap<*, *>) {
                            val emap = entry as MutableMap<String, Any?>
                            if (emap.containsKey("enchantment") && !emap.containsKey("enchantments")) {
                                emap["enchantments"] = emap.remove("enchantment")
                            }
                        }
                    }
                    val sub = (pmap["predicates"] as? MutableMap<String, Any?>) ?: linkedMapOf()
                    sub["minecraft:enchantments"] = ench
                    pmap["predicates"] = sub
                    changed = true
                }
            }
            for (v in map.values.toList()) {
                if (rewriteLootPredicates(v)) changed = true
            }
        }
        is MutableList<*> -> {
            for (v in node) {
                if (rewriteLootPredicates(v)) changed = true
            }
        }
    }
    return changed
}

@Suppress("UNCHECKED_CAST")
fun convertIngredient1212(node: Any?, outData: File? = null): Any? {
    return when (node) {
        is Map<*, *> -> {
            val item = node["item"]
            val tag = node["tag"]
            when {
                item is String -> item
                tag is String -> "#$tag"
                else -> node
            }
        }
        is List<*> -> {
            val converted = node.map { convertIngredient1212(it, outData) }
            if (converted.size == 1) {
                converted[0]
            } else if (outData != null && converted.any { it is String && it.startsWith("#") }) {
                val values = converted.filterIsInstance<String>()
                val hash = Integer.toHexString(values.joinToString("|").hashCode())
                val tagName = "compat_ing_$hash"
                val tagFile = File(outData, "ic2port/tags/item/$tagName.json")
                tagFile.parentFile.mkdirs()
                val tagJson = linkedMapOf("replace" to false, "values" to values)
                tagFile.writeText(JsonOutput.prettyPrint(JsonOutput.toJson(tagJson)), Charsets.UTF_8)
                "#ic2port:$tagName"
            } else {
                converted
            }
        }
        else -> node
    }
}

val srcResourcesDir = rootProject.file("../fabric-1.20.1/src/main/resources")

val generate121Data = tasks.register("generate121Data") {
    val srcData = File(srcResourcesDir, "data")
    val srcItemModels = File(srcResourcesDir, "assets/ic2port/models/item")
    val srcArmorDir = File(srcResourcesDir, "assets/ic2port/textures/models/armor")
    inputs.dir(srcData)
    if (use1214ItemModels && srcItemModels.exists()) {
        inputs.dir(srcItemModels)
    }
    if (use1212Equipment && srcArmorDir.exists()) {
        inputs.dir(srcArmorDir)
    }
    inputs.property("use1212RecipeFormat", use1212RecipeFormat)
    inputs.property("use1212Equipment", use1212Equipment)
    inputs.property("use1214ItemModels", use1214ItemModels)
    inputs.property("use1215AdvBackground", use1215AdvBackground)
    outputs.dir(generatedDataDir)

    doLast {
        val outRoot = generatedDataDir.get().asFile
        if (outRoot.exists()) outRoot.deleteRecursively()
        val outData = File(outRoot, "data")
        val slurper = JsonSlurper()

        srcData.walkTopDown().filter { it.isFile }.forEach { f ->
            var rel = srcData.toPath().relativize(f.toPath()).toString().replace('\\', '/')
            rel = rel
                .replace("ic2port/recipes/", "ic2port/recipe/")
                .replace("ic2port/advancements/", "ic2port/advancement/")
                .replace("ic2port/loot_tables/", "ic2port/loot_table/")
                .replace("/tags/blocks/", "/tags/block/")
                .replace("/tags/items/", "/tags/item/")
                .replace("/tags/fluids/", "/tags/fluid/")

            val dst = File(outData, rel)
            dst.parentFile.mkdirs()
            if (!f.name.endsWith(".json")) {
                f.copyTo(dst, overwrite = true)
                return@forEach
            }

            var text = f.readText(Charsets.UTF_8).replace("\"minecraft:grass\"", "\"minecraft:short_grass\"")
            if (rel.startsWith("ic2port/recipe/")) {
                val parsed = slurper.parseText(text)
                if (parsed is MutableMap<*, *>) {
                    @Suppress("UNCHECKED_CAST")
                    val map = parsed as MutableMap<String, Any?>
                    var changed = false
                    val res = map["result"]
                    if (res is String) {
                        map["result"] = linkedMapOf("id" to res)
                        changed = true
                    } else if (res is MutableMap<*, *>) {
                        @Suppress("UNCHECKED_CAST")
                        val rmap = res as MutableMap<String, Any?>
                        if (rmap.containsKey("item")) {
                            rmap["id"] = rmap.remove("item")
                            changed = true
                        }
                    }
                    if (use1212RecipeFormat) {
                        val key = map["key"]
                        if (key is MutableMap<*, *>) {
                            @Suppress("UNCHECKED_CAST")
                            val kmap = key as MutableMap<String, Any?>
                            for (k in kmap.keys.toList()) {
                                kmap[k] = convertIngredient1212(kmap[k], outData)
                            }
                            changed = true
                        }
                        val ings = map["ingredients"]
                        if (ings is List<*>) {
                            map["ingredients"] = ings.map { convertIngredient1212(it, outData) }
                            changed = true
                        }
                        if (map.containsKey("ingredient")) {
                            map["ingredient"] = convertIngredient1212(map["ingredient"], outData)
                            changed = true
                        }
                    }
                    if (changed) {
                        text = JsonOutput.prettyPrint(JsonOutput.toJson(map))
                    }
                }
            } else if (rel.startsWith("ic2port/advancement/")) {
                val parsed = slurper.parseText(text)
                var changed = false
                if (parsed is MutableMap<*, *>) {
                    @Suppress("UNCHECKED_CAST")
                    val map = parsed as MutableMap<String, Any?>
                    val display = map["display"]
                    if (display is MutableMap<*, *>) {
                        val icon = display["icon"]
                        if (icon is MutableMap<*, *>) {
                            @Suppress("UNCHECKED_CAST")
                            val imap = icon as MutableMap<String, Any?>
                            if (imap.containsKey("item")) {
                                imap["id"] = imap.remove("item")
                                changed = true
                            }
                        }
                        if (use1215AdvBackground) {
                            val bg = display["background"]
                            if (bg is String && bg.contains(":textures/") && bg.endsWith(".png")) {
                                @Suppress("UNCHECKED_CAST")
                                (display as MutableMap<String, Any?>)["background"] =
                                    bg.replace(":textures/", ":").removeSuffix(".png")
                                changed = true
                            }
                        }
                    }
                    val criteria = map["criteria"]
                    if (criteria is Map<*, *>) {
                        for (crit in criteria.values) {
                            if (crit is Map<*, *>) {
                                val cond = crit["conditions"]
                                if (cond is Map<*, *>) {
                                    val items = cond["items"]
                                    if (items is MutableList<*>) {
                                        if (rewriteTagPredicates(items)) changed = true
                                    }
                                }
                            }
                        }
                    }
                    if (changed) {
                        text = JsonOutput.prettyPrint(JsonOutput.toJson(map))
                    }
                }
            } else if (rel.startsWith("ic2port/loot_table/")) {
                text = text.replace("\"minecraft:set_nbt\"", "\"minecraft:set_custom_data\"")
                val parsed = slurper.parseText(text)
                if (rewriteLootPredicates(parsed)) {
                    text = JsonOutput.prettyPrint(JsonOutput.toJson(parsed))
                }
            }
            dst.writeText(text, Charsets.UTF_8)
        }

        val nonRepairableTag = File(outData, "ic2port/tags/item/non_repairable.json")
        nonRepairableTag.parentFile.mkdirs()
        nonRepairableTag.writeText("{\n  \"replace\": false,\n  \"values\": []\n}\n", Charsets.UTF_8)

        if (use1214ItemModels && srcItemModels.exists()) {
            val outItems = File(outRoot, "assets/ic2port/items")
            outItems.mkdirs()
            val excludedAliases = setOf(
                "bronze_plate", "canned_food", "copper_plate", "dense_bronze_plate",
                "dense_lapis_plate", "dense_obsidian_plate", "dense_steel_plate",
                "gold_plate", "iron_plate", "lapis_plate", "lead_plate",
                "obsidian_plate", "refined_iron", "silver_plate", "steel_plate", "tin_plate"
            )
            val chargeSubmodelRe = Regex(".*_[1-4]$")
            srcItemModels.listFiles { f -> f.isFile && f.name.endsWith(".json") }?.forEach { f ->
                val id = f.nameWithoutExtension
                if ((id in excludedAliases || chargeSubmodelRe.matches(id)) && !id.startsWith("universal_fluid_cell") && !id.startsWith("crystal_memory")) {
                    return@forEach
                }
                val baseModel = "ic2port:item/$id"
                val baseNode: MutableMap<String, Any?> = linkedMapOf(
                    "type" to "minecraft:model",
                    "model" to baseModel
                )
                if (id == "rubber_leaves") {
                    baseNode["tints"] = listOf(linkedMapOf("type" to "minecraft:constant", "value" to -8345771))
                }
                val modelDef = linkedMapOf<String, Any?>("model" to baseNode)
                try {
                    val parsed = slurper.parseText(f.readText(Charsets.UTF_8))
                    if (parsed is Map<*, *> && parsed["overrides"] is List<*>) {
                        val overrides = parsed["overrides"] as List<*>
                        if (overrides.isNotEmpty()) {
                            val first = overrides.lastOrNull() as? Map<*, *>
                            val pred = first?.get("predicate") as? Map<*, *>
                            val ovModel = first?.get("model") as? String
                            if (pred != null && ovModel != null && pred.size == 1 && pred.containsKey("damage")) {
                                val entries = overrides.mapNotNull { ov ->
                                    val om = ov as? Map<*, *> ?: return@mapNotNull null
                                    val p = om["predicate"] as? Map<*, *> ?: return@mapNotNull null
                                    val m = om["model"] as? String ?: return@mapNotNull null
                                    val th = (p["damage"] as? Number)?.toDouble() ?: return@mapNotNull null
                                    linkedMapOf<String, Any?>(
                                        "threshold" to th,
                                        "model" to linkedMapOf("type" to "minecraft:model", "model" to m)
                                    )
                                }.sortedBy { (it["threshold"] as Number).toDouble() }
                                if (entries.isNotEmpty()) {
                                    modelDef["model"] = linkedMapOf<String, Any?>(
                                        "type" to "minecraft:range_dispatch",
                                        "property" to "minecraft:damage",
                                        "fallback" to baseNode,
                                        "entries" to entries
                                    )
                                }
                            } else if (pred != null && ovModel != null && pred.size == 1 && pred.containsKey("ic2port:charge")) {
                                val entries = overrides.mapNotNull { ov ->
                                    val om = ov as? Map<*, *> ?: return@mapNotNull null
                                    val p = om["predicate"] as? Map<*, *> ?: return@mapNotNull null
                                    val m = om["model"] as? String ?: return@mapNotNull null
                                    val th = (p["ic2port:charge"] as? Number)?.toDouble() ?: return@mapNotNull null
                                    linkedMapOf<String, Any?>(
                                        "threshold" to th,
                                        "model" to linkedMapOf("type" to "minecraft:model", "model" to m)
                                    )
                                }.sortedBy { (it["threshold"] as Number).toDouble() }
                                if (entries.isNotEmpty()) {
                                    modelDef["model"] = linkedMapOf<String, Any?>(
                                        "type" to "minecraft:range_dispatch",
                                        "property" to "ic2port:charge",
                                        "fallback" to baseNode,
                                        "entries" to entries
                                    )
                                }
                            } else if (pred != null && ovModel != null && pred.size == 1
                                && (pred.containsKey("ic2port:active")
                                    || pred.containsKey("ic2port:encoded")
                                    || pred.containsKey("ic2port:filled"))) {
                                val prop = pred.keys.first().toString()
                                val onTrue: MutableMap<String, Any?> = linkedMapOf(
                                    "type" to "minecraft:model",
                                    "model" to ovModel
                                )
                                if (id == "universal_fluid_cell") {
                                    onTrue["tints"] = listOf(
                                        linkedMapOf("type" to "minecraft:constant", "value" to -1),
                                        linkedMapOf("type" to "ic2port:fluid_cell")
                                    )
                                }
                                modelDef["model"] = linkedMapOf<String, Any?>(
                                    "type" to "minecraft:condition",
                                    "property" to prop,
                                    "on_true" to onTrue,
                                    "on_false" to baseNode
                                )
                            }
                        }
                    }
                } catch (e: Exception) {
                    logger.warn("Failed to parse item model overrides for {}: {}", f.name, e.message)
                }
                File(outItems, "$id.json").writeText(JsonOutput.prettyPrint(JsonOutput.toJson(modelDef)), Charsets.UTF_8)
            }
        }

        if (use1212Equipment) {
            val outEquip = File(
                outRoot,
                if (use1214ItemModels) "assets/ic2port/equipment" else "assets/ic2port/models/equipment"
            )
            outEquip.mkdirs()
            val outHumanoid = File(outRoot, "assets/ic2port/textures/entity/equipment/humanoid").apply { mkdirs() }
            val outLeggings = File(outRoot, "assets/ic2port/textures/entity/equipment/humanoid_leggings").apply { mkdirs() }
            val armorMats = listOf(
                "bronze", "composite", "hazmat", "rubber", "batpack", "advbatpack",
                "lappack", "energypack", "jetpack", "solar", "nightvision", "nano", "quantum"
            )
            for (mat in armorMats) {
                val eq = linkedMapOf(
                    "layers" to linkedMapOf(
                        "humanoid" to listOf(linkedMapOf("texture" to "ic2port:$mat")),
                        "humanoid_leggings" to listOf(linkedMapOf("texture" to "ic2port:$mat"))
                    )
                )
                File(outEquip, "$mat.json").writeText(JsonOutput.prettyPrint(JsonOutput.toJson(eq)), Charsets.UTF_8)
                val layer1 = File(srcArmorDir, "${mat}_layer_1.png")
                if (layer1.isFile) layer1.copyTo(File(outHumanoid, "$mat.png"), overwrite = true)
                val layer2 = File(srcArmorDir, "${mat}_layer_2.png")
                if (layer2.isFile) layer2.copyTo(File(outLeggings, "$mat.png"), overwrite = true)
            }
        }

        // Ensure MC 1.21.9+ KeyBinding.Category translation key exists without mutating fabric-1.20.1.
        val outLangDir = File(outRoot, "assets/ic2port/lang").apply { mkdirs() }
        for (langName in listOf("en_us.json", "ru_ru.json")) {
            val srcLang = File(srcResourcesDir, "assets/ic2port/lang/$langName")
            if (srcLang.isFile) {
                val rawLang = srcLang.readText(Charsets.UTF_8)
                val patched = if (rawLang.contains("\"key.category.ic2port.keys\"")) {
                    rawLang
                } else {
                    rawLang.replace(
                        "\"category.ic2port\": \"Industrial Craft 2\",",
                        "\"category.ic2port\": \"Industrial Craft 2\",\n  \"key.category.ic2port.keys\": \"Industrial Craft 2\","
                    )
                }
                File(outLangDir, langName).writeText(patched, Charsets.UTF_8)
            }
        }

        // Split-atlas compatibility: ensure dynamite/fluid_dynamite block models reference block atlas textures.
        val srcDynTex = File(srcResourcesDir, "assets/ic2port/textures/item/ic2/dynamite.png")
        val srcStickyTex = File(srcResourcesDir, "assets/ic2port/textures/item/ic2/dynamite_sticky.png")
        val outExpTexDir = File(outRoot, "assets/ic2port/textures/block/ic2/explosive").apply { mkdirs() }
        val outBlockModelDir = File(outRoot, "assets/ic2port/models/block").apply { mkdirs() }
        if (srcDynTex.isFile) {
            srcDynTex.copyTo(File(outExpTexDir, "dynamite_cross.png"), overwrite = true)
            File(outBlockModelDir, "dynamite.json").writeText(JsonOutput.prettyPrint(JsonOutput.toJson(linkedMapOf(
                "parent" to "minecraft:block/cross",
                "textures" to linkedMapOf("cross" to "ic2port:block/ic2/explosive/dynamite_cross")
            ))), Charsets.UTF_8)
        }
        if (srcStickyTex.isFile) {
            srcStickyTex.copyTo(File(outExpTexDir, "dynamite_sticky_cross.png"), overwrite = true)
            File(outBlockModelDir, "fluid_dynamite.json").writeText(JsonOutput.prettyPrint(JsonOutput.toJson(linkedMapOf(
                "parent" to "minecraft:block/cross",
                "textures" to linkedMapOf("cross" to "ic2port:block/ic2/explosive/dynamite_sticky_cross")
            ))), Charsets.UTF_8)
        }
    }
}

tasks.processResources {
    dependsOn(generate121Data)
    inputs.property("version", modVer)
    inputs.property("mc_range", mcRange)
    inputs.property("loader_version", loaderVersion)
    inputs.property("fapi_min", fapiMin)
    inputs.property("has_jei", hasJei)

    from(srcResourcesDir) {
        include("assets/**")
        exclude("assets/ic2port/models/block/dynamite.json")
        exclude("assets/ic2port/models/block/fluid_dynamite.json")
        exclude("assets/ic2port/lang/en_us.json")
        if (use1212Equipment) {
            exclude("assets/ic2port/textures/models/armor/*.png")
        }
        exclude("assets/ic2port/lang/ru_ru.json")
    }
    from(generatedDataDir)

    val jeiLine = if (hasJei) """    "jei_mod_plugin": ["com.ic2port.fabric.v121.compat.Ic2JeiPlugin1201"],""" else ""
    val breaksBlock = if (mcVersion == "1.21.11") {
        "  \"breaks\": {\n    \"jade\": \"<=21.1.6+fabric\"\n  },"
    } else {
        ""
    }
    inputs.property("mc_version", mcVersion)
    inputs.property("use1214ItemModels", use1214ItemModels)
    filesMatching("fabric.mod.json") {
        expand(
            "version" to modVer,
            "mc_range" to mcRange,
            "loader_version" to loaderVersion,
            "fapi_min" to fapiMin
        )
        if (hasJei || breaksBlock.isNotEmpty()) {
            filter { line ->
                var out = line
                if (hasJei && line.contains("\"rei_client\"")) {
                    out = "$out\n$jeiLine"
                }
                if (breaksBlock.isNotEmpty() && line.contains("\"depends\"")) {
                    out = "$breaksBlock\n$out"
                }
                out
            }
        }
    }
    if (use1214ItemModels) {
        filesMatching("ic2port.mixins.json") {
            filter { line ->
                if (line.contains("\"injectors\"")) {
                    """  "client": ["TintSourceTypesAccessor", "BooleanPropertiesAccessor", "NumericPropertiesAccessor"],
$line"""
                } else line
            }
        }
    }
}

tasks.register<JavaExec>("automationContractTest") {
    dependsOn(tasks.testClasses, tasks.processResources)
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("com.ic2port.fabric.v121.AutomationContractTest")
}

tasks.named<Test>("test") {
    failOnNoDiscoveredTests = false
}

tasks.named("check") {
    dependsOn("automationContractTest")
}

tasks.matching { it.name == "runServer" }.configureEach {
    if (this is JavaExec) {
        standardInput = System.`in`
        minHeapSize = "128m"
        maxHeapSize = "896m"
        jvmArgs("-XX:+UseSerialGC", "-XX:MaxMetaspaceSize=256m", "-XX:ReservedCodeCacheSize=96m")
        systemProperty("ic2port.selftest", findProperty("ic2portSelfTest")?.toString() ?: "false")
        systemProperty("ic2port.fuzztest", findProperty("ic2portFuzzTest")?.toString() ?: "false")
        systemProperty("ic2port.perfbench", findProperty("ic2portPerfBench")?.toString() ?: "false")
        if (isSelfTest) {
            val testDirectory = layout.buildDirectory.dir("selftest-server").get().asFile
            val resultFile = File(testDirectory, "result.txt")
            systemProperty("ic2port.selftest.result", resultFile.absolutePath)
            doFirst {
                testDirectory.mkdirs()
                workingDir = testDirectory
                val acceptedEula = rootProject.file("run/eula.txt")
                if (acceptedEula.exists()) File(testDirectory, "eula.txt").writeText(acceptedEula.readText())
                File(testDirectory, "server.properties").writeText(
                    "server-ip=127.0.0.1\nserver-port=0\nlevel-name=world\nview-distance=2\nsimulation-distance=2\n"
                )
                resultFile.writeText("NOT_RUN")
            }
            doLast {
                if (!resultFile.exists() || resultFile.readText().trim() != "PASS") {
                    throw GradleException("Dedicated-server self-test failed. See build/selftest-server/logs/latest.log")
                }
            }
        }
    }
}

tasks.matching { it.name == "runClient" }.configureEach {
    if (this is JavaExec) {
        minHeapSize = "128m"
        maxHeapSize = "1024m"
        jvmArgs("-XX:+UseSerialGC", "-XX:MaxMetaspaceSize=256m", "-XX:ReservedCodeCacheSize=128m")
        systemProperty("ic2port.clientselftest", findProperty("ic2portClientSelfTest")?.toString() ?: "false")
        if (isClientSelfTest) {
            val clientTestDir = layout.buildDirectory.dir("selftest-client").get().asFile
            val clientResultFile = File(clientTestDir, "result.txt")
            systemProperty("ic2port.clientselftest.result", clientResultFile.absolutePath)
            doFirst {
                clientTestDir.mkdirs()
                workingDir = clientTestDir
                clientResultFile.writeText("NOT_RUN")
            }
            doLast {
                if (!clientResultFile.exists() || clientResultFile.readText().trim() != "PASS") {
                    throw GradleException("Client self-test failed. See build/selftest-client/logs/latest.log")
                }
            }
        }
    }
}
