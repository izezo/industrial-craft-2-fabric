import groovy.json.JsonOutput
import groovy.json.JsonSlurper

plugins {
    id("net.fabricmc.fabric-loom")
    id("java-library")
}

val mcVersion = property("minecraft_version").toString()
val mcRange = property("mc_range").toString()
val loaderVersion = property("loader_version").toString()
val fabricVersion = property("fabric_version").toString()
val fapiMin = property("fapi_min").toString()
val reiVersion = property("rei_version").toString()
val archVersion = property("arch_version").toString()
val clothConfigVersion = property("cloth_config_version").toString()
val jadeVersion = property("jade_version").toString()
val modmenuVersion = property("modmenu_version").toString()
val jeiVersion = property("jei_version").toString()

val modVer = (findProperty("releaseVersion") ?: property("mod_version")).toString()
group = "com.ic2port"
version = modVer

base {
    archivesName.set("ic2port-fabric-$mcVersion")
}

stonecutter {
    // Version-specific 26.x string replacements will be added here as needed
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
    implementation("net.fabricmc:fabric-loader:$loaderVersion")
    implementation("net.fabricmc.fabric-api:fabric-api:$fabricVersion")

    compileOnly("maven.modrinth:rei:$reiVersion")
    compileOnly("maven.modrinth:architectury-api:$archVersion")
    compileOnly("me.shedaniel.cloth:basic-math:0.6.1")
    compileOnly("maven.modrinth:jade:$jadeVersion")
    compileOnly("com.terraformersmc:modmenu:$modmenuVersion")
    compileOnly("mezz.jei:jei-$mcVersion-fabric-api:$jeiVersion")

    val compatMode = findProperty("ic2portTestCompatMods")?.toString() ?: "false"
    val testJei = findProperty("ic2portTestJei")?.toString() == "true" || compatMode == "jei"
    if (compatMode == "true" || compatMode == "rei" || compatMode == "jei") {
        runtimeOnly("com.terraformersmc:modmenu:$modmenuVersion") {
            exclude(group = "net.fabricmc", module = "fabric-loader")
            exclude(group = "net.fabricmc.fabric-api")
        }
        runtimeOnly("maven.modrinth:jade:$jadeVersion") {
            exclude(group = "net.fabricmc", module = "fabric-loader")
            exclude(group = "net.fabricmc.fabric-api")
        }
        if (testJei) {
            runtimeOnly("mezz.jei:jei-$mcVersion-fabric:$jeiVersion") {
                exclude(group = "net.fabricmc", module = "fabric-loader")
                exclude(group = "net.fabricmc.fabric-api")
            }
        } else {
            runtimeOnly("maven.modrinth:architectury-api:$archVersion") {
                exclude(group = "net.fabricmc", module = "fabric-loader")
                exclude(group = "net.fabricmc.fabric-api")
            }
            runtimeOnly("maven.modrinth:cloth-config:$clothConfigVersion") {
                exclude(group = "net.fabricmc", module = "fabric-loader")
                exclude(group = "net.fabricmc.fabric-api")
            }
            runtimeOnly("me.shedaniel.cloth:basic-math:0.6.1")
            runtimeOnly("maven.modrinth:rei:$reiVersion") {
                exclude(group = "net.fabricmc", module = "fabric-loader")
                exclude(group = "net.fabricmc.fabric-api")
            }
        }
    }
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
    withSourcesJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(25)
}

val generatedDataDir = layout.buildDirectory.dir("generated-data")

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
fun convertIngredient26(node: Any?, outData: File? = null): Any? {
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
            val converted = node.map { convertIngredient26(it, outData) }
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

val is263Plus = stonecutter.eval(mcVersion, ">=26.3")
val is264Plus = stonecutter.eval(mcVersion, ">=26.4")

@Suppress("UNCHECKED_CAST")
fun convertBlockStates263(node: Any?): Any? {
    return when (node) {
        is MutableMap<*, *> -> {
            val map = node as MutableMap<String, Any?>
            if (map.containsKey("Name") && map.keys.all { it == "Name" || it == "Properties" }) {
                val props = map["Properties"]
                if (props is Map<*, *> && props.isNotEmpty()) {
                    linkedMapOf("id" to map["Name"], "properties" to props)
                } else {
                    map["Name"]
                }
            } else {
                for (k in map.keys.toList()) {
                    map[k] = convertBlockStates263(map[k])
                }
                map
            }
        }
        is List<*> -> node.map { convertBlockStates263(it) }
        else -> node
    }
}

@Suppress("UNCHECKED_CAST")
fun convertLootCondition263(node: Any?): Any? {
    if (node !is Map<*, *>) return node
    val m = node as Map<String, Any?>
    val cond = m["condition"]?.toString() ?: return node
    return when (cond) {
        "minecraft:match_tool" -> {
            val pred = m["predicate"] as? Map<*, *>
            val items = pred?.get("items") as? List<*>
            val enchants = pred?.get("enchantments") as? List<*>
            when {
                items != null && items.contains("minecraft:shears") -> "minecraft:tool/can_shear"
                enchants != null && enchants.any { it is Map<*, *> && it["enchantment"] == "minecraft:silk_touch" } -> "minecraft:tool/can_silk_touch"
                else -> error("Unsupported match_tool condition in 26.3 loot converter: $m")
            }
        }
        "minecraft:any_of" -> {
            val terms = (m["terms"] as List<*>).map { convertLootCondition263(it) }
            linkedMapOf("type" to "minecraft:any_of", "terms" to terms)
        }
        "minecraft:inverted" -> {
            linkedMapOf("type" to "minecraft:inverted", "term" to convertLootCondition263(m["term"]))
        }
        "minecraft:block_state_property" -> {
            linkedMapOf("type" to "minecraft:match_block", "blocks" to m["block"], "state" to m["properties"])
        }
        "minecraft:random_chance" -> {
            linkedMapOf("type" to "minecraft:random_chance", "chance" to m["chance"])
        }
        "minecraft:survives_explosion" -> {
            linkedMapOf("type" to "minecraft:survives_explosion")
        }
        else -> {
            val copy = linkedMapOf<String, Any?>("type" to cond)
            for ((k, v) in m) if (k != "condition") copy[k] = v
            copy
        }
    }
}

@Suppress("UNCHECKED_CAST")
fun convertLootFunction263(node: Any?): Any? {
    if (node !is Map<*, *>) return node
    val m = node as Map<String, Any?>
    val fn = m["function"]?.toString() ?: return node
    val out = linkedMapOf<String, Any?>("type" to fn)
    for ((k, v) in m) {
        if (k == "function") continue
        if (fn == "minecraft:set_count" && k == "count" && v is Map<*, *>) {
            val cm = linkedMapOf<String, Any?>()
            for ((ck, cv) in v) {
                cm[ck.toString()] = if ((ck == "min" || ck == "max") && cv is Number) cv.toInt() else cv
            }
            out[k] = cm
        } else {
            out[k] = v
        }
    }
    return out
}

@Suppress("UNCHECKED_CAST")
fun convertLootTable263(node: Any?): Any? {
    return when (node) {
        is MutableMap<*, *> -> {
            val src = node as MutableMap<String, Any?>
            val out = linkedMapOf<String, Any?>()
            for ((k, v) in src) {
                when (k) {
                    "conditions" -> {
                        val list = (v as List<*>).map { convertLootCondition263(it) }
                        if (list.size == 1) {
                            out["condition"] = list[0]
                        } else if (list.size > 1) {
                            out["condition"] = linkedMapOf("type" to "minecraft:all_of", "terms" to list)
                        }
                    }
                    "functions" -> {
                        val list = (v as List<*>).map { convertLootFunction263(it) }
                        out["modifier"] = if (list.size == 1) list[0] else list
                    }
                    else -> out[k] = convertLootTable263(v)
                }
            }
            out
        }
        is List<*> -> node.map { convertLootTable263(it) }
        else -> node
    }
}

val generate26Data = tasks.register("generate26Data") {
    val srcData = File(srcResourcesDir, "data")
    val srcItemModels = File(srcResourcesDir, "assets/ic2port/models/item")
    val srcArmorDir = File(srcResourcesDir, "assets/ic2port/textures/models/armor")
    inputs.property("is263Plus", is263Plus)
    inputs.property("is264Plus", is264Plus)
    inputs.dir(srcData)
    if (srcItemModels.exists()) {
        inputs.dir(srcItemModels)
    }
    if (srcArmorDir.exists()) {
        inputs.dir(srcArmorDir)
    }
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
            if (is263Plus) {
                rel = rel.replace("ic2port/worldgen/configured_feature/", "ic2port/worldgen/feature/")
            }

            val dst = File(outData, rel)
            dst.parentFile.mkdirs()
            if (!f.name.endsWith(".json")) {
                f.copyTo(dst, overwrite = true)
                return@forEach
            }

            var text = f.readText(Charsets.UTF_8).replace("\"minecraft:grass\"", "\"minecraft:short_grass\"")
            if (is264Plus && rel.contains("/tags/fluid/")) {
                val parsed = slurper.parseText(text)
                if (parsed is MutableMap<*, *>) {
                    @Suppress("UNCHECKED_CAST")
                    val map = parsed as MutableMap<String, Any?>
                    val vals = map["values"]
                    if (vals is List<*>) {
                        map["values"] = vals.filterNot {
                            val s = it.toString()
                            s.endsWith("_flowing") || s == "minecraft:flowing_water" || s == "minecraft:flowing_lava"
                        }
                        text = JsonOutput.prettyPrint(JsonOutput.toJson(map))
                    }
                }
            }
            if (rel.startsWith("ic2port/loot_table/")) {
                text = text.replace("\"minecraft:set_nbt\"", "\"minecraft:set_custom_data\"")
                val parsed = slurper.parseText(text)
                if (is263Plus) {
                    text = JsonOutput.prettyPrint(JsonOutput.toJson(convertLootTable263(parsed)))
                } else if (rewriteLootPredicates(parsed)) {
                    text = JsonOutput.prettyPrint(JsonOutput.toJson(parsed))
                }
            } else if (is263Plus && rel.startsWith("ic2port/worldgen/")) {
                val parsed = slurper.parseText(text)
                if (parsed is MutableMap<*, *>) {
                    @Suppress("UNCHECKED_CAST")
                    val map = parsed as MutableMap<String, Any?>
                    if (rel.startsWith("ic2port/worldgen/feature/")) {
                        val cfg = map.remove("config")
                        if (cfg is Map<*, *>) {
                            for ((k, v) in cfg) {
                                map[k.toString()] = v
                            }
                        }
                    }
                    text = JsonOutput.prettyPrint(JsonOutput.toJson(convertBlockStates263(map)))
                }
            }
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
                    val key = map["key"]
                    if (key is MutableMap<*, *>) {
                        @Suppress("UNCHECKED_CAST")
                        val kmap = key as MutableMap<String, Any?>
                        for (k in kmap.keys.toList()) {
                            kmap[k] = convertIngredient26(kmap[k], outData)
                        }
                        changed = true
                    }
                    val ings = map["ingredients"]
                    if (ings is List<*>) {
                        map["ingredients"] = ings.map { convertIngredient26(it, outData) }
                        changed = true
                    }
                    if (map.containsKey("ingredient")) {
                        map["ingredient"] = convertIngredient26(map["ingredient"], outData)
                        changed = true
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
                        val bg = display["background"]
                        if (bg is String && bg.contains(":textures/") && bg.endsWith(".png")) {
                            @Suppress("UNCHECKED_CAST")
                            (display as MutableMap<String, Any?>)["background"] =
                                bg.replace(":textures/", ":").removeSuffix(".png")
                            changed = true
                        }
                    }
                    val criteria = map["criteria"]
                    if (criteria is Map<*, *>) {
                        for (crit in criteria.values) {
                            if (crit is Map<*, *>) {
                                val cond = crit["conditions"]
                                if (cond is Map<*, *>) {
                                    if (is263Plus && crit["trigger"] == "minecraft:recipe_unlocked") {
                                        @Suppress("UNCHECKED_CAST")
                                        val cmap = cond as MutableMap<String, Any?>
                                        if (cmap.containsKey("recipe")) {
                                            cmap["recipes"] = cmap.remove("recipe")
                                            changed = true
                                        }
                                    }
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
            }
            dst.writeText(text, Charsets.UTF_8)
        }

        val nonRepairableTag = File(outData, "ic2port/tags/item/non_repairable.json")
        nonRepairableTag.parentFile.mkdirs()
        nonRepairableTag.writeText("{\n  \"replace\": false,\n  \"values\": []\n}\n", Charsets.UTF_8)

        if (srcItemModels.exists()) {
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

            val outEquip = File(outRoot, "assets/ic2port/equipment")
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

        // Ensure MC 26.x KeyMapping.Category translation key exists without mutating fabric-1.20.1.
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

        // MC 26.x splits block and item atlases; block models cannot reference ic2port:item/* sprites.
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
        // Item models must reference ic2port:item/* sprites under split block/item atlases.
        val outItemModelDir = File(outRoot, "assets/ic2port/models/item").apply { mkdirs() }
        val srcGlassPaneItemTex = File(srcResourcesDir, "assets/ic2port/textures/item/reinforced_glass_pane.png")
        if (srcGlassPaneItemTex.isFile) {
            File(outItemModelDir, "reinforced_glass_pane.json").writeText(JsonOutput.prettyPrint(JsonOutput.toJson(linkedMapOf(
                "parent" to "minecraft:item/generated",
                "textures" to linkedMapOf("layer0" to "ic2port:item/reinforced_glass_pane")
            ))), Charsets.UTF_8)
        }
        val srcSaplingBlockTex = File(srcResourcesDir, "assets/ic2port/textures/block/ic2/resource/rubber_sapling.png")
        if (srcSaplingBlockTex.isFile) {
            val outSaplingItemTexDir = File(outRoot, "assets/ic2port/textures/item/ic2/resource").apply { mkdirs() }
            srcSaplingBlockTex.copyTo(File(outSaplingItemTexDir, "rubber_sapling.png"), overwrite = true)
            File(outItemModelDir, "rubber_sapling.json").writeText(JsonOutput.prettyPrint(JsonOutput.toJson(linkedMapOf(
                "parent" to "minecraft:item/generated",
                "textures" to linkedMapOf("layer0" to "ic2port:item/ic2/resource/rubber_sapling")
            ))), Charsets.UTF_8)
        }
    }
}

tasks.processResources {
    dependsOn(generate26Data)
    inputs.property("version", modVer)
    inputs.property("mc_range", mcRange)
    inputs.property("loader_version", loaderVersion)
    inputs.property("fapi_min", fapiMin)

    from(srcResourcesDir) {
        include("assets/**")
        exclude("assets/ic2port/models/block/dynamite.json")
        exclude("assets/ic2port/models/block/fluid_dynamite.json")
        exclude("assets/ic2port/models/item/reinforced_glass_pane.json")
        exclude("assets/ic2port/models/item/rubber_sapling.json")
        exclude("assets/ic2port/lang/en_us.json")
        exclude("assets/ic2port/textures/models/armor/*.png")
        exclude("assets/ic2port/lang/ru_ru.json")
    }
    from(generatedDataDir)

    inputs.property("is264Plus", is264Plus)
    filesMatching("fabric.mod.json") {
        expand(
            "version" to modVer,
            "mc_range" to mcRange,
            "loader_version" to loaderVersion,
            "fapi_min" to fapiMin
        )
    }
    if (!is264Plus) {
        filesMatching("ic2port.mixins.json") {
            filter { line ->
                if (line.contains("\"injectors\"")) {
                    """  "client": ["ItemTintSourcesAccessor", "ConditionalItemModelPropertiesAccessor", "RangeSelectItemModelPropertiesAccessor"],
$line"""
                } else line
            }
        }
    }
}

tasks.register<JavaExec>("automationContractTest") {
    dependsOn(tasks.testClasses, tasks.processResources)
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("com.ic2port.fabric.v26.AutomationContractTest")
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
