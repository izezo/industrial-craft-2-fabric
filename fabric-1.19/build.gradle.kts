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
val clothConfigCoord = property("cloth_config_coord").toString()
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
    replacements.string(eval(current.version, "<1.19.4")) {
        replace("net.minecraft.registry.RegistryKeys.BLOCK", "/*fq*/com.ic2port.fabric.v119.util.Reg119.BLOCK_KEY")
        replace("(world.getRegistryManager())", "()")
        replace(", world.getRegistryManager()", "/* rm-wrm */")
        replace(", server.getRegistryManager()", "/* rm-srm */")
        replace(", world.getServer().getRegistryManager()", "/* rm-wsrm */")
        replace(".getControllingPassenger()", ".getPrimaryPassenger()")
        replace("BlockPos.ofFloored(", "new BlockPos(")
        replace(".getHorizontalPlayerFacing()", ".getPlayerFacing()")
        replace("World.ExplosionSourceType.TNT", "net.minecraft.world.explosion.Explosion.DestructionType.BREAK")
        replace("World.ExplosionSourceType.BLOCK", "net.minecraft.world.explosion.Explosion.DestructionType.DESTROY")
        replace(".isReplaceable()", ".getMaterial().isReplaceable()")
        replace(".getCommandTags()", ".getScoreboardTags()")
        replace(".addCommandTag(", ".addScoreboardTag(")
        replace(".hasPrecipitation()", ".getPrecipitation() != net.minecraft.world.biome.Biome.Precipitation.NONE")
    }
    replacements.string(eval(current.version, "<1.19.3")) {
        replace("net.minecraft.registry.Registries.", "/*fq*/com.ic2port.fabric.v119.util.Reg119.")
        replace("import net.minecraft.registry.Registries;", "import com.ic2port.fabric.v119.util.Reg119;")
        replace("Registries.", "Reg119.")
        replace("import net.minecraft.registry.Registry;", "import net.minecraft.util.registry.Registry;")
        replace("import net.minecraft.registry.RegistryKey;", "import net.minecraft.util.registry.RegistryKey;")
        replace("import net.minecraft.registry.RegistryKeys;", "/* regkeys */")
        replace("import net.minecraft.registry.DefaultedRegistry;", "import net.minecraft.util.registry.DefaultedRegistry;")
        replace("import net.minecraft.registry.entry.", "import net.minecraft.util.registry.")
        replace("net.minecraft.registry.tag.", "net.minecraft.tag.")
        replace("RegistryKeys.PLACED_FEATURE", "com.ic2port.fabric.v119.util.Reg119.PLACED_FEATURE_KEY")
        replace("RegistryKeys.CONFIGURED_FEATURE", "com.ic2port.fabric.v119.util.Reg119.CONFIGURED_FEATURE_KEY")
        replace("RegistryKeys.ITEM", "com.ic2port.fabric.v119.util.Reg119.ITEM_KEY")
        replace("RegistryKeys.BLOCK", "com.ic2port.fabric.v119.util.Reg119.BLOCK_KEY")
        replace("RegistryKeys.FLUID", "com.ic2port.fabric.v119.util.Reg119.FLUID_KEY")
        replace("SoundEvent.of(", "com.ic2port.fabric.v119.util.Reg119.soundEvent(")
        replace("ButtonWidget.builder(", "com.ic2port.fabric.v119.util.Btn119.builder(")
        replace("net.minecraft.client.gui.tooltip.Tooltip.of(", "/*fq*/com.ic2port.fabric.v119.util.Btn119.tooltipOf(")
        replace("Tooltip.of(", "com.ic2port.fabric.v119.util.Btn119.tooltipOf(")
        replace("import net.minecraft.client.gui.tooltip.Tooltip;", "/* tooltip */")
        replace(", FeatureFlags.VANILLA_FEATURES", "/* rm-ff */")
        replace(", CraftingRecipeCategory.MISC", "/* rm-cmisc */")
        replace(", CraftingRecipeCategory.EQUIPMENT", "/* rm-cequip */")
        replace(", net.minecraft.recipe.book.CraftingRecipeCategory.EQUIPMENT", "/* rm-fqcequip */")
        replace("import net.minecraft.recipe.book.CraftingRecipeCategory;", "/* crc */")
        replace("import net.minecraft.network.packet.Packet;", "import net.minecraft.network.Packet;")
        replace("import org.joml.Matrix3f;", "import net.minecraft.util.math.Matrix3f;")
        replace("import org.joml.Matrix4f;", "import net.minecraft.util.math.Matrix4f;")
        replace("import org.joml.Vector3f;", "import net.minecraft.util.math.Vec3f;")
        replace("import net.minecraft.util.math.RotationAxis;", "/*ra*/import net.minecraft.util.math.Vec3f;")
        replace("RotationAxis.", "Vec3f.")
        replace("new Vector3f(", "new Vec3f(")
        replace("world.scheduleBlockTick(", "world.createAndScheduleBlockTick(")
        replace("world.scheduleFluidTick(", "world.createAndScheduleFluidTick(")
        replace(".getContents().getId()", ".getId()")
        replace("TooltipContext.Default.BASIC", "TooltipContext.Default.NORMAL")
        replace("widget.getX()", "widget.x")
        replace("widget.getY()", "widget.y")
        replace("bw.getX()", "bw.x")
        replace("bw.getY()", "bw.y")
        replace("row.control().setY(y + 2);", "row.control().y = y + 2;")
        replace(".rotationDegrees(", ".getDegreesQuaternion(")
        replace("quickMove(", "transferSlot(")
        replace("onClosed(", "close(")
    }
    replacements.string(eval(current.version, "<1.19")) {
        replace("Text.literal(", "com.ic2port.fabric.v119.util.Text119.literal(")
        replace("Text.translatable(", "com.ic2port.fabric.v119.util.Text119.translatable(")
        replace("Text.empty()", "com.ic2port.fabric.v119.util.Text119.empty()")
        replace("import net.minecraft.util.math.random.Random;", "/*mc-rng*/import java.util.Random;")
        replace("Random.create()", "com.ic2port.fabric.v119.util.Rand119.create()")
        replace("net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage.", "/*fq*/com.ic2port.fabric.v119.util.Fluid119.SingleFluidStorage.")
        replace("import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;", "import com.ic2port.fabric.v119.util.Fluid119.SingleFluidStorage;")
        replace("FluidStorageUtil.interactWithFluidStorage(", "com.ic2port.fabric.v119.util.Fluid119.interactWithFluidStorage(")
        replace("import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorageUtil;", "/* fsu */")
        replace("ContainerItemContext.withConstant(", "ContainerItemContext.withInitial(")
        replace(".isUltrawarm()", ".isUltrawarm()/*no*/")
        replace(".ultrawarm()", ".isUltrawarm()")
        replace("e.canHit()", "e.collides()")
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
        modCompileOnly("maven.modrinth:jei:$jeiVersion")
    }

    val compatMode = findProperty("ic2portTestCompatMods")?.toString() ?: "false"
    val testJei = findProperty("ic2portTestJei")?.toString() == "true" || compatMode == "jei"
    if (compatMode == "true" || compatMode == "rei" || compatMode == "jei") {
        modRuntimeOnly("com.terraformersmc:modmenu:$modmenuVersion") {
            exclude(group = "net.fabricmc", module = "fabric-loader")
            exclude(group = "net.fabricmc.fabric-api")
        }
        modRuntimeOnly("maven.modrinth:jade:$jadeVersion") {
            exclude(group = "net.fabricmc", module = "fabric-loader")
            exclude(group = "net.fabricmc.fabric-api")
        }
        if (testJei && hasJei) {
            modRuntimeOnly("maven.modrinth:jei:$jeiVersion") {
                exclude(group = "net.fabricmc", module = "fabric-loader")
                exclude(group = "net.fabricmc.fabric-api")
            }
        } else {
            modRuntimeOnly("maven.modrinth:architectury-api:$archVersion") {
                exclude(group = "net.fabricmc", module = "fabric-loader")
                exclude(group = "net.fabricmc.fabric-api")
            }
            modRuntimeOnly(clothConfigCoord) {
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
    options.release.set(17)
}

val generatedDataDir = layout.buildDirectory.dir("generated-data")
val hasDamageTypes = stonecutter.eval(stonecutter.current.version, ">=1.19.4")
val is119OrNewer = stonecutter.eval(stonecutter.current.version, ">=1.19")
val srcResourcesDir = rootProject.file("../fabric-1.20.1/src/main/resources")

val generate119Data = tasks.register("generate119Data") {
    val srcData = File(srcResourcesDir, "data")
    inputs.dir(srcData)
    inputs.property("hasDamageTypes", hasDamageTypes)
    inputs.property("is119OrNewer", is119OrNewer)
    inputs.property("rewriteAnyOf", true)
    inputs.property("rewriteWoolCarpets", !is119OrNewer)
    outputs.dir(generatedDataDir)

    doLast {
        val outRoot = generatedDataDir.get().asFile
        if (outRoot.exists()) outRoot.deleteRecursively()
        val outData = File(outRoot, "data")
        val slurper = JsonSlurper()

        srcData.walkTopDown().filter { it.isFile }.forEach { f ->
            val rel = srcData.toPath().relativize(f.toPath()).toString().replace('\\', '/')
            if (rel == "minecraft/tags/items/trimmable_armor.json") return@forEach
            if (!hasDamageTypes && (rel.startsWith("ic2port/damage_type/") || rel.startsWith("minecraft/tags/damage_type/"))) {
                return@forEach
            }
            if (!is119OrNewer && rel == "minecraft/tags/blocks/dampens_vibrations.json") {
                return@forEach
            }

            val dst = File(outData, rel)
            dst.parentFile.mkdirs()

            if (!is119OrNewer && rel == "ic2port/ic2_chest_loot.json") {
                val parsed = slurper.parseText(f.readText(Charsets.UTF_8))
                if (parsed is MutableMap<*, *>) {
                    @Suppress("UNCHECKED_CAST")
                    val map = parsed as MutableMap<String, Any?>
                    val tables = map["tables"]
                    if (tables is MutableMap<*, *>) {
                        @Suppress("UNCHECKED_CAST")
                        (tables as MutableMap<String, Any?>).remove("minecraft:chests/ancient_city")
                    } else {
                        map.remove("minecraft:chests/ancient_city")
                    }
                    dst.writeText(JsonOutput.prettyPrint(JsonOutput.toJson(map)), Charsets.UTF_8)
                    return@forEach
                }
            }

            if (rel.startsWith("ic2port/loot_tables/") && f.name.endsWith(".json")) {
                val text = f.readText(Charsets.UTF_8)
                if (text.contains("\"minecraft:any_of\"")) {
                    dst.writeText(text.replace("\"minecraft:any_of\"", "\"minecraft:alternative\""), Charsets.UTF_8)
                    return@forEach
                }
            }

            if (!is119OrNewer && rel.startsWith("ic2port/recipes/") && f.name.endsWith(".json")) {
                val text = f.readText(Charsets.UTF_8)
                if (text.contains("\"minecraft:wool_carpets\"")) {
                    dst.writeText(text.replace("\"minecraft:wool_carpets\"", "\"minecraft:carpets\""), Charsets.UTF_8)
                    return@forEach
                }
            }

            f.copyTo(dst, overwrite = true)
        }

        if (!is119OrNewer) {
            val srcModels = File(srcResourcesDir, "assets/ic2port/models/block")
            val doorMap = mapOf(
                "minecraft:block/door_bottom_left_open" to "minecraft:block/door_bottom_rh",
                "minecraft:block/door_bottom_right_open" to "minecraft:block/door_bottom",
                "minecraft:block/door_bottom_left" to "minecraft:block/door_bottom",
                "minecraft:block/door_bottom_right" to "minecraft:block/door_bottom_rh",
                "minecraft:block/door_top_left_open" to "minecraft:block/door_top_rh",
                "minecraft:block/door_top_right_open" to "minecraft:block/door_top",
                "minecraft:block/door_top_left" to "minecraft:block/door_top",
                "minecraft:block/door_top_right" to "minecraft:block/door_top_rh"
            )
            val outModels = File(outRoot, "assets/ic2port/models/block")
            outModels.mkdirs()
            srcModels.listFiles { file ->
                file.isFile && file.name.startsWith("reinforced_door_") && file.name.endsWith(".json")
            }?.forEach { f ->
                var text = f.readText(Charsets.UTF_8)
                for ((fromParent, toParent) in doorMap) {
                    text = text.replace("\"$fromParent\"", "\"$toParent\"")
                }
                File(outModels, f.name).writeText(text, Charsets.UTF_8)
            }
        }
    }
}

tasks.processResources {
    dependsOn(generate119Data)
    inputs.property("version", modVer)
    inputs.property("mc_range", mcRange)
    inputs.property("loader_version", loaderVersion)
    inputs.property("fapi_min", fapiMin)

    doFirst {
        if (destinationDir.exists()) destinationDir.deleteRecursively()
    }

    from(srcResourcesDir) {
        include("assets/**")
        if (!is119OrNewer) {
            exclude("assets/ic2port/models/block/reinforced_door_*.json")
        }
    }
    from(generatedDataDir)

    filesMatching("fabric.mod.json") {
        expand(
            "version" to modVer,
            "mc_range" to mcRange,
            "loader_version" to loaderVersion,
            "fapi_min" to fapiMin
        )
    }
}

tasks.register<JavaExec>("automationContractTest") {
    dependsOn(tasks.testClasses, tasks.processResources)
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("com.ic2port.fabric.v119.AutomationContractTest")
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
