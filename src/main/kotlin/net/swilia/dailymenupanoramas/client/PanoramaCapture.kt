package net.swilia.dailymenupanoramas.client

//? if <26.1 {
import com.mojang.brigadier.arguments.IntegerArgumentType
import com.mojang.brigadier.builder.LiteralArgumentBuilder
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper
import net.fabricmc.loader.api.FabricLoader
import net.swilia.dailymenupanoramas.IrisBypass
import net.minecraft.client.MinecraftClient
import net.minecraft.client.option.KeyBinding
import net.minecraft.client.util.InputUtil
import net.minecraft.entity.Entity
import net.minecraft.entity.EquipmentSlot
import net.minecraft.entity.LivingEntity
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.item.ItemStack
import net.minecraft.text.ClickEvent
import net.minecraft.text.Text
import net.minecraft.util.Identifier
import org.lwjgl.glfw.GLFW
import org.slf4j.LoggerFactory
//?} else {
/*import com.mojang.brigadier.arguments.IntegerArgumentType
import com.mojang.brigadier.builder.LiteralArgumentBuilder
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource
import net.fabricmc.loader.api.FabricLoader
import net.swilia.dailymenupanoramas.IrisBypass
import net.minecraft.client.MinecraftClient
import net.minecraft.text.ClickEvent
import net.minecraft.text.Text
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import org.slf4j.LoggerFactory
*///?}

//? if <26.1 {
object PanoramaCapture {
    private const val SYNC_INTERVAL_TICKS = 40
    private const val BIND_TIMEOUT_MS = 20_000L
    private val LOGGER = LoggerFactory.getLogger("DailyMenuPanoramas")

    private var panoramaKey: KeyBinding? = null
    private var sceneKey: KeyBinding? = null
    private var ticks = 0
    private var lastSynced: String? = null
    private var awaitingSceneSince: Long = -1L
    private var pendingPanorama = false
    private var pendingScene = false
    private var pendingPolicy = false
    private var deferredTicks = 0
    private var capturing = false
    private var warnedIxeris = false
    //? if >=1.21.9 {
    private var ixerisTask: IxerisPanoramaTask? = null
    //?}

    fun init() {
        //? if <1.21.9 {
        panoramaKey = KeyBindingHelper.registerKeyBinding(
            KeyBinding("key.daily_menu_panoramas.capture_panorama", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, "key.categories.daily_menu_panoramas")
        )
        sceneKey = KeyBindingHelper.registerKeyBinding(
            KeyBinding("key.daily_menu_panoramas.capture_scene", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, "key.categories.daily_menu_panoramas")
        )
        //?} else {
        /*val category = KeyBinding.Category.create(Identifier.of("daily_menu_panoramas", "main"))
        panoramaKey = KeyBindingHelper.registerKeyBinding(
            KeyBinding("key.daily_menu_panoramas.capture_panorama", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, category)
        )
        sceneKey = KeyBindingHelper.registerKeyBinding(
            KeyBinding("key.daily_menu_panoramas.capture_scene", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, category)
        )
        *///?}

        ClientCommandRegistrationCallback.EVENT.register { dispatcher, _ ->
            val root = LiteralArgumentBuilder.literal<FabricClientCommandSource>("dmp")
                .then(ClientCommandManager.literal("panorama").executes { requestPanorama(); 1 })
                .then(ClientCommandManager.literal("scene").executes { requestScene(); 1 })
                .then(ClientCommandManager.literal("bind").executes { bindLatest(MinecraftClient.getInstance()); 1 })
                .then(ClientCommandManager.literal("sync").executes { forceSync(MinecraftClient.getInstance()); 1 })
                .then(ClientCommandManager.literal("scenes").executes { openFolder(MinecraftClient.getInstance(), PolyPlusLobbyBridge.scenesFolder()); 1 })
                .then(ClientCommandManager.literal("cache").executes { openFolder(MinecraftClient.getInstance(), PolyPlusLobbyBridge.cacheRootFolder()); 1 })
                .then(ClientCommandManager.literal("captures").executes { openFolder(MinecraftClient.getInstance(), PolyPlusLobbyBridge.panoramasRoot()); 1 })
                .then(
                    ClientCommandManager.literal("size")
                        .executes { showSize(MinecraftClient.getInstance()); 1 }
                        .then(
                            ClientCommandManager.argument("value", IntegerArgumentType.integer(PanoramaConfig.MIN_PANORAMA_RESOLUTION, PanoramaConfig.MAX_PANORAMA_RESOLUTION))
                                .executes { ctx -> setSize(IntegerArgumentType.getInteger(ctx, "value")); 1 }
                        )
                )
                .then(
                    ClientCommandManager.literal("telemetry")
                        .then(
                            ClientCommandManager.literal("test").executes {
                                val sent = Telemetry.testSend()
                                message(
                                    MinecraftClient.getInstance(),
                                    Text.translatable(
                                        if (sent) "message.daily_menu_panoramas.telemetry_sent"
                                        else "message.daily_menu_panoramas.telemetry_off"
                                    )
                                )
                                1
                            }
                        )
                        .then(
                            ClientCommandManager.literal("policy").executes {
                                pendingPolicy = true
                                1
                            }
                        )
                )
            dispatcher.root.addChild(root.build())
        }
    }

    fun tick(client: MinecraftClient) {
        if (pendingPolicy) {
            pendingPolicy = false
            ScreenCompat.setScreen(client, TelemetryPolicyScreen(null))
        }
        //? if >=1.21.9 {
        val task = ixerisTask
        if (task != null) {
            if (task.tick(client)) {
                ixerisTask = null
                capturing = false
            }
            return
        }
        //?}
        while (panoramaKey?.wasPressed() == true) requestPanorama()
        while (sceneKey?.wasPressed() == true) requestScene()

        if (pendingPanorama || pendingScene) {
            deferredTicks++
            if (deferredTicks >= 2) {
                val doPanorama = pendingPanorama
                val doScene = pendingScene
                pendingPanorama = false
                pendingScene = false
                deferredTicks = 0
                if (doPanorama) {
                    capturePanorama(client)
                } else if (doScene) {
                    startSceneCapture(client)
                }
            }
        } else {
            deferredTicks = 0
        }

        if (awaitingSceneSince > 0L) {
            val scene = PolyPlusLobbyBridge.newestSceneSince(awaitingSceneSince)
            if (scene != null) {
                awaitingSceneSince = -1L
                if (PolyPlusLobbyBridge.bindSceneFile(scene)) {
                    val folder = PolyPlusLobbyBridge.lastSceneFolder ?: PolyPlusLobbyBridge.currentSceneFolder() ?: scene.parentFile
                    message(client, Text.translatable("message.daily_menu_panoramas.scene_captured", savedPath(client, folder)).styled { it.withClickEvent(ClickEvent.OpenFile(folder.absolutePath)) })
                } else {
                    message(client, Text.translatable("message.daily_menu_panoramas.bind_no_panorama"))
                }
            } else if (System.currentTimeMillis() - awaitingSceneSince > BIND_TIMEOUT_MS) {
                awaitingSceneSince = -1L
                message(client, Text.translatable("message.daily_menu_panoramas.scene_timeout"))
            }
        }

        if (++ticks % SYNC_INTERVAL_TICKS == 0) syncPanorama(false)
    }

    private fun forceSync(client: MinecraftClient) {
        lastSynced = null
        syncPanorama(true)
        message(client, Text.translatable("message.daily_menu_panoramas.synced"))
    }

    private fun syncPanorama(force: Boolean) {
        if (!PolyPlusLobbyBridge.isPresent()) return
        try {
            PolyPlusLobbyBridge.yieldPolyPlusPanorama()
            val id: Identifier = PanoramaLogic.getPanoramaId()
            val key = id.toString()
            if (!force && key == lastSynced) return
            lastSynced = key
            PolyPlusLobbyBridge.onPanoramaChosen(id)
        } catch (_: Exception) {
        }
    }

    private fun requestPanorama() {
        if (capturing) return
        pendingPanorama = true
        pendingScene = false
        deferredTicks = 0
    }

    private fun requestScene() {
        if (capturing) return
        pendingScene = true
        pendingPanorama = false
        deferredTicks = 0
    }

    private fun capturePanorama(client: MinecraftClient) {
        if (capturing) return
        capturing = true
        var async = false
        try {
            val dir = java.io.File(FabricLoader.getInstance().configDir.toFile(), "daily_menu_panoramas/panoramas/" + stamp())
            dir.mkdirs()
            //? if >=1.21.9 {
            if (FabricLoader.getInstance().isModLoaded("ixeris")) {
                if (!warnedIxeris) {
                    warnedIxeris = true
                    LOGGER.info("[DMP] Using tick-based panorama capture because of Ixeris")
                }
                startIxerisCapture(client, dir)
                async = true
                return
            }
            //?}
            withRenderDistance(client) {
                hideForCapture(client) {
                    takePanorama(client, dir)
                }
            }
            message(client, Text.translatable("message.daily_menu_panoramas.panorama_captured", savedPath(client, dir)).styled { it.withClickEvent(ClickEvent.OpenFile(dir.absolutePath)) })
        } catch (e: Exception) {
            LOGGER.warn("Panorama capture failed", e)
            message(client, Text.translatable("message.daily_menu_panoramas.panorama_failed", e.message ?: ""))
        } finally {
            if (!async) capturing = false
        }
    }

    //? if >=1.21.9 {
    private fun startIxerisCapture(client: MinecraftClient, dir: java.io.File) {
        if (client.world == null || client.player == null) throw IllegalStateException("join a world first")
        val resolution = PanoramaConfig.panoramaResolution.coerceIn(PanoramaConfig.MIN_PANORAMA_RESOLUTION, PanoramaConfig.MAX_PANORAMA_RESOLUTION)
        ixerisTask = IxerisPanoramaTask(client, dir, resolution) { error ->
            if (error == null) {
                message(client, Text.translatable("message.daily_menu_panoramas.panorama_captured", savedPath(client, dir)).styled { it.withClickEvent(ClickEvent.OpenFile(dir.absolutePath)) })
            } else {
                LOGGER.warn("Panorama capture failed", error)
                message(client, Text.translatable("message.daily_menu_panoramas.panorama_failed", error.message ?: ""))
            }
            ixerisTask = null
            capturing = false
        }
    }
    //?}

    private fun hideForCapture(client: MinecraftClient, block: () -> Unit) {
        val state = beginHide(client)
        try {
            block()
        } finally {
            state.restore()
        }
    }

    private fun beginHide(client: MinecraftClient): HideState {
        val mode = PanoramaConfig.captureVisibility
        val world = client.world
        if (mode == "none" || world == null) return HideState()
        val hidden = ArrayList<Entity>()
        val named = ArrayList<Entity>()
        val customs = ArrayList<Pair<Entity, Text?>>()
        val stripped = ArrayList<Pair<LivingEntity, List<Pair<EquipmentSlot, ItemStack>>>>()
        val slots = listOf(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND)
        for (entity in world.entities) {
            if (entity === client.player) continue
            val hide = when (mode) {
                "players" -> entity is PlayerEntity
                "entities" -> entity !is PlayerEntity
                "both" -> true
                else -> false
            }
            if (!hide) continue
            if (!entity.isInvisible) {
                entity.isInvisible = true
                hidden.add(entity)
            }
            if (entity.isCustomNameVisible) {
                entity.isCustomNameVisible = false
                named.add(entity)
            }
            if (entity.customName != null) {
                customs.add(entity to entity.customName)
                entity.customName = null
            }
            if (entity is LivingEntity) {
                val previous = slots.mapNotNull { slot ->
                    val stack = entity.getEquippedStack(slot)
                    if (stack.isEmpty) null else slot to stack
                }
                if (previous.isNotEmpty()) {
                    for ((slot, _) in previous) entity.equipStack(slot, ItemStack.EMPTY)
                    stripped.add(entity to previous)
                }
            }
        }
        return HideState(hidden, named, customs, stripped)
    }

    private class HideState(
        private val hidden: List<Entity> = emptyList(),
        private val named: List<Entity> = emptyList(),
        private val customs: List<Pair<Entity, Text?>> = emptyList(),
        private val stripped: List<Pair<LivingEntity, List<Pair<EquipmentSlot, ItemStack>>>> = emptyList()
    ) {
        fun restore() {
            for ((entity, previous) in stripped) {
                for ((slot, stack) in previous) entity.equipStack(slot, stack)
            }
            for ((entity, name) in customs) {
                entity.customName = name
            }
            for (entity in named) {
                entity.isCustomNameVisible = true
            }
            for (entity in hidden) {
                entity.isInvisible = false
            }
        }
    }

    //? if >=1.21.9 {
    private class IxerisPanoramaTask(
        private val client: MinecraftClient,
        private val dir: java.io.File,
        private val resolution: Int,
        private val onDone: (Throwable?) -> Unit
    ) {
        private val logger = LoggerFactory.getLogger("DailyMenuPanoramas")
        private var phase = 0
        private var face = 0
        private var wait = 2
        private var oldYaw = 0.0f
        private var oldPitch = 0.0f
        private var oldLastYaw = 0.0f
        private var oldLastPitch = 0.0f
        private var oldHudHidden = false
        private var oldFov = 0
        private var oldFramebufferWidth = 0
        private var oldFramebufferHeight = 0
        private var hideState: HideState? = null

        fun tick(client: MinecraftClient): Boolean {
            if (client.currentScreen != null) {
                if (phase == 0) {
                    onDone(IllegalStateException("close menus first"))
                } else {
                    fail(IllegalStateException("menu opened"))
                }
                return true
            }
            if (phase == 0) {
                val player = client.player
                val world = client.world
                if (player == null || world == null) {
                    onDone(IllegalStateException("join a world first"))
                    return true
                }
                oldHudHidden = client.options.hudHidden
                oldFramebufferWidth = client.window.getFramebufferWidth()
                oldFramebufferHeight = client.window.getFramebufferHeight()
                oldYaw = player.getYaw()
                oldPitch = player.getPitch()
                oldLastYaw = player.lastYaw
                oldLastPitch = player.lastPitch
                oldFov = client.options.fov.value
                client.options.fov.value = 90
                client.options.hudHidden = true
                client.gameRenderer.setBlockOutlineEnabled(false)
                hideState = beginHide(client)
                IxerisCaptureState.active = true
                IxerisCaptureState.resolution = resolution
                IrisBypass.beginCapture()
                client.framebuffer.resize(resolution, resolution)
                setAngle(player, 0)
                wait = 10
                phase = 1
                return false
            }
            if (phase == 1) {
                val player = client.player
                if (player == null || client.world == null) {
                    fail(IllegalStateException("world closed"))
                    return true
                }
                if (wait > 0) {
                    wait--
                    return false
                }
                if (face >= 6) {
                    finish()
                    return true
                }
                captureFace(face)
                face++
                if (face < 6) {
                    setAngle(player, face)
                    wait = 5
                } else {
                    wait = 1
                }
                return false
            }
            return true
        }

        private fun captureFace(index: Int) {
            val file = java.io.File(dir, "panorama_$index.png")
            try {
                //? if <1.21.6 {
                net.minecraft.client.util.ScreenshotRecorder.takeScreenshot(client.framebuffer) { image ->
                //?} else {
                /*net.minecraft.client.util.ScreenshotRecorder.takeScreenshot(client.framebuffer, 1) { image ->
                *///?}
                    net.minecraft.util.Util.getIoWorkerExecutor().execute {
                        try {
                            image.use { it.writeTo(file) }
                        } catch (e: Exception) {
                            logger.warn("[DMP] panorama face {} failed", index, e)
                        }
                    }
                }
            } catch (e: Exception) {
                logger.warn("[DMP] panorama face {} failed", index, e)
            }
        }

        private fun setAngle(player: PlayerEntity, face: Int) {
            when (face) {
                0 -> {
                    player.setYaw(oldYaw)
                    player.setPitch(0.0f)
                }
                1 -> {
                    player.setYaw((oldYaw + 90.0f) % 360.0f)
                    player.setPitch(0.0f)
                }
                2 -> {
                    player.setYaw((oldYaw + 180.0f) % 360.0f)
                    player.setPitch(0.0f)
                }
                3 -> {
                    player.setYaw((oldYaw - 90.0f) % 360.0f)
                    player.setPitch(0.0f)
                }
                4 -> {
                    player.setYaw(oldYaw)
                    player.setPitch(-90.0f)
                }
                else -> {
                    player.setYaw(oldYaw)
                    player.setPitch(90.0f)
                }
            }
            player.lastYaw = player.getYaw()
            player.lastPitch = player.getPitch()
        }

        private fun finish() {
            restore()
            onDone(null)
        }

        private fun fail(error: Throwable) {
            restore()
            onDone(error)
        }

        private fun restore() {
            IxerisCaptureState.active = false
            IxerisCaptureState.resolution = 0
            IrisBypass.endCapture()
            hideState?.restore()
            hideState = null
            client.options.hudHidden = oldHudHidden
            client.options.fov.value = oldFov
            client.gameRenderer.setBlockOutlineEnabled(true)
            client.framebuffer.resize(oldFramebufferWidth, oldFramebufferHeight)
            client.player?.let {
                it.setYaw(oldYaw)
                it.setPitch(oldPitch)
                it.lastYaw = oldLastYaw
                it.lastPitch = oldLastPitch
            }
        }
    }
    //?}

    private fun withRenderDistance(client: MinecraftClient, block: () -> Unit) {
        val option = client.options.viewDistance
        val previous = option.value
        val target = previous.coerceAtLeast(32)
        if (target != previous) {
            LOGGER.info("[DMP] panorama render distance {} -> {}", previous, target)
            option.value = target
        }
        try {
            block()
        } finally {
            if (target != previous) option.value = previous
        }
    }

    private fun startSceneCapture(client: MinecraftClient) {
        if (!PolyPlusLobbyBridge.isPresent()) {
            message(client, Text.translatable("message.daily_menu_panoramas.no_polyplus"))
            return
        }
        if (client.world == null || client.player == null) {
            message(client, Text.translatable("message.daily_menu_panoramas.join_world"))
            return
        }
        awaitingSceneSince = System.currentTimeMillis()
        if (PolyPlusLobbyBridge.captureScene()) {
            message(client, Text.translatable("message.daily_menu_panoramas.capturing"))
        } else {
            awaitingSceneSince = -1L
            message(client, Text.translatable("message.daily_menu_panoramas.capture_failed"))
        }
    }

    private fun bindLatest(client: MinecraftClient) {
        val since = System.currentTimeMillis() - 60_000L
        val scene = PolyPlusLobbyBridge.newestSceneSince(since) ?: PolyPlusLobbyBridge.newestSceneSince(0L)
        if (scene != null && PolyPlusLobbyBridge.bindSceneFile(scene)) {
            val folder = PolyPlusLobbyBridge.lastSceneFolder ?: PolyPlusLobbyBridge.currentSceneFolder() ?: scene.parentFile
            message(client, Text.translatable("message.daily_menu_panoramas.scene_captured", savedPath(client, folder)).styled { it.withClickEvent(ClickEvent.OpenFile(folder.absolutePath)) })
        } else {
            message(client, Text.translatable("message.daily_menu_panoramas.no_scene"))
        }
    }

    private fun takePanorama(client: MinecraftClient, dir: java.io.File) {
        val resolution = PanoramaConfig.panoramaResolution.coerceIn(PanoramaConfig.MIN_PANORAMA_RESOLUTION, PanoramaConfig.MAX_PANORAMA_RESOLUTION)
        val fileType = java.io.File::class.java
        val method = client.javaClass.methods.firstOrNull {
            it.returnType == Text::class.java &&
                (it.parameterTypes.contentEquals(arrayOf(fileType)) ||
                    it.parameterTypes.contentEquals(arrayOf(fileType, Integer.TYPE, Integer.TYPE)))
        } ?: throw IllegalStateException("takePanorama not found")

        val start = System.nanoTime()
        IrisBypass.beginCapture()
        try {
            if (IrisBypass.supported() && !IrisBypass.setFailed()) {
                LOGGER.info("[DMP] panorama {}x{} w/ iris shaneningans disabled", resolution, resolution)
            } else {
                LOGGER.info("[DMP] panorama {}x{} without the iris (supported={}, setFailed={})", resolution, resolution, IrisBypass.supported(), IrisBypass.setFailed())
            }

            if (method.parameterCount >= 3) {
                method.invoke(client, dir, resolution, resolution)
            } else {
                method.invoke(client, dir)
            }
        } finally {
            IrisBypass.endCapture()
            LOGGER.info("[DMP] panorama capture done in {} ms", (System.nanoTime() - start) / 1_000_000)
        }
    }

    private fun showSize(client: MinecraftClient) {
        val r = PanoramaConfig.panoramaResolution
        message(client, Text.translatable("message.daily_menu_panoramas.size_current", r, r))
    }

    private fun setSize(value: Int) {
        PanoramaConfig.panoramaResolution = value.coerceIn(PanoramaConfig.MIN_PANORAMA_RESOLUTION, PanoramaConfig.MAX_PANORAMA_RESOLUTION)
        PanoramaConfig.save()
        val r = PanoramaConfig.panoramaResolution
        message(MinecraftClient.getInstance(), Text.translatable("message.daily_menu_panoramas.size_set", r, r))
    }

    private fun stamp(): String =
        java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))

    private fun openFolder(client: MinecraftClient, dir: java.io.File) {
        try {
            dir.mkdirs()
            net.minecraft.util.Util.getOperatingSystem().open(dir)
        } catch (e: Exception) {
            LOGGER.warn("Could not open folder {}", dir, e)
            message(client, Text.literal(dir.absolutePath).styled { it.withClickEvent(ClickEvent.OpenFile(dir.absolutePath)) })
        }
    }

    private fun savedPath(client: MinecraftClient, file: java.io.File): String = try {
        client.runDirectory.toPath().relativize(file.toPath()).toString().replace('\\', '/')
    } catch (_: Exception) {
        file.name
    }

    private fun message(client: MinecraftClient, text: Text) {
        try {
            client.inGameHud.chatHud.addMessage(Text.literal("\u00a76[DMP]\u00a7r ").append(text))
        } catch (_: Exception) {
            LOGGER.info(text.string)
        }
    }
}
//?} else {
/*object PanoramaCapture {
    private val LOGGER = LoggerFactory.getLogger("DailyMenuPanoramas")
    private var pendingCapture = false
    private var pendingSource: FabricClientCommandSource? = null
    private var pendingPolicy = false
    private var deferredTicks = 0
    private var capturing = false
    private var warnedIxeris = false

    fun init() {
        ClientCommandRegistrationCallback.EVENT.register { dispatcher, _ ->
            val root = LiteralArgumentBuilder.literal<FabricClientCommandSource>("dmp")
                .then(
                    ClientCommandManager.literal("panorama").executes { ctx ->
                        requestCapture(ctx.source)
                        1
                    }
                )
                .then(
                    ClientCommandManager.literal("size")
                        .executes { ctx ->
                            showSize(ctx.source)
                            1
                        }
                        .then(
                            ClientCommandManager.argument(
                                "value",
                                IntegerArgumentType.integer(PanoramaConfig.MIN_PANORAMA_RESOLUTION, PanoramaConfig.MAX_PANORAMA_RESOLUTION)
                            ).executes { ctx ->
                                setSize(ctx.source, IntegerArgumentType.getInteger(ctx, "value"))
                                1
                            }
                        )
                )
                .then(
                    ClientCommandManager.literal("telemetry")
                        .then(
                            ClientCommandManager.literal("policy").executes {
                                pendingPolicy = true
                                1
                            }
                        )
                        .then(
                            ClientCommandManager.literal("test").executes { ctx ->
                                val sent = Telemetry.testSend()
                                message(
                                    ctx.source,
                                    Text.translatable(
                                        if (sent) "message.daily_menu_panoramas.telemetry_sent"
                                        else "message.daily_menu_panoramas.telemetry_off"
                                    )
                                )
                                1
                            }
                        )
                )
            dispatcher.root.addChild(root.build())
        }
    }

    fun tick(client: MinecraftClient) {
        if (pendingPolicy) {
            pendingPolicy = false
            ScreenCompat.setScreen(client, TelemetryPolicyScreen(null))
        }
        if (!pendingCapture) {
            deferredTicks = 0
            return
        }
        deferredTicks++
        if (deferredTicks < 2) return
        val source = pendingSource
        pendingCapture = false
        pendingSource = null
        deferredTicks = 0
        if (source != null) capture(source, client)
    }

    private fun requestCapture(source: FabricClientCommandSource) {
        if (capturing) return
        pendingCapture = true
        pendingSource = source
        deferredTicks = 0
        message(source, Text.translatable("message.daily_menu_panoramas.capturing"))
    }

    private fun capture(source: FabricClientCommandSource, client: MinecraftClient) {
        if (capturing) return
        capturing = true
        try {
            if (!warnedIxeris && FabricLoader.getInstance().isModLoaded("ixeris")) {
                warnedIxeris = true
                LOGGER.warn("[DMP] Ixeris detected: panorama capture resizes the window, which can stall Ixeris' GLFW replay queue. If the game freezes, update or disable Ixeris while capturing.")
            }
            val dir = java.io.File(FabricLoader.getInstance().configDir.toFile(), "daily_menu_panoramas/panoramas/" + stamp())
            dir.mkdirs()
            val resolution = PanoramaConfig.panoramaResolution
            val start = System.nanoTime()
            IrisBypass.beginCapture()
            try {
                LOGGER.info("[DMP] panorama {}x{} on 26.x (shaneningans)", resolution, resolution)
                withRenderDistance(client) {
                    hideForCapture(client) {
                        client.grabPanoramixScreenshot(dir)
                    }
                }
            } finally {
                IrisBypass.endCapture()
                LOGGER.info("[DMP] panorama capture done in {} ms", (System.nanoTime() - start) / 1_000_000)
            }
            message(
                source,
                Text.translatable("message.daily_menu_panoramas.panorama_captured", savedPath(client, dir))
                    .withStyle { it.withClickEvent(ClickEvent.OpenFile(dir)) }
            )
        } catch (e: Exception) {
            LOGGER.warn("Panorama capture failed", e)
            message(source, Text.translatable("message.daily_menu_panoramas.panorama_failed", e.message ?: ""))
        } finally {
            capturing = false
        }
    }

    private fun hideForCapture(client: MinecraftClient, block: () -> Unit) {
        val mode = PanoramaConfig.captureVisibility
        val level = client.level
        if (mode == "none" || level == null) {
            block()
            return
        }
        val hidden = ArrayList<Entity>()
        val named = ArrayList<Entity>()
        val customs = ArrayList<Pair<Entity, Component?>>()
        val stripped = ArrayList<Pair<LivingEntity, List<Pair<EquipmentSlot, ItemStack>>>>()
        val slots = listOf(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND)
        try {
            for (entity in level.entitiesForRendering()) {
                if (entity === client.player) continue
                val hide = when (mode) {
                    "players" -> entity is Player
                    "entities" -> entity !is Player
                    "both" -> true
                    else -> false
                }
                if (!hide) continue
                if (!entity.isInvisible) {
                    entity.isInvisible = true
                    hidden.add(entity)
                }
                if (entity.isCustomNameVisible) {
                    entity.isCustomNameVisible = false
                    named.add(entity)
                }
                if (entity.customName != null) {
                    customs.add(entity to entity.customName)
                    entity.customName = null
                }
                if (entity is LivingEntity) {
                    val previous = slots.mapNotNull { slot ->
                        val stack = entity.getItemBySlot(slot)
                        if (stack.isEmpty) null else slot to stack
                    }
                    if (previous.isNotEmpty()) {
                        for ((slot, _) in previous) entity.setItemSlot(slot, ItemStack.EMPTY)
                        stripped.add(entity to previous)
                    }
                }
            }
            block()
        } finally {
            for ((entity, previous) in stripped) {
                for ((slot, stack) in previous) entity.setItemSlot(slot, stack)
            }
            for ((entity, name) in customs) {
                entity.customName = name
            }
            for (entity in named) {
                entity.isCustomNameVisible = true
            }
            for (entity in hidden) {
                entity.isInvisible = false
            }
        }
    }

    private fun withRenderDistance(client: MinecraftClient, block: () -> Unit) {
        val option = client.options.renderDistance()
        val previous = option.get()
        val target = previous.coerceAtLeast(32)
        if (target != previous) {
            LOGGER.info("[DMP] panorama render distance {} -> {}", previous, target)
            option.set(target)
        }
        try {
            block()
        } finally {
            if (target != previous) option.set(previous)
        }
    }

    private fun showSize(source: FabricClientCommandSource) {
        val r = PanoramaConfig.panoramaResolution
        message(source, Text.translatable("message.daily_menu_panoramas.size_current", r, r))
    }

    private fun setSize(source: FabricClientCommandSource, value: Int) {
        PanoramaConfig.panoramaResolution = value.coerceIn(PanoramaConfig.MIN_PANORAMA_RESOLUTION, PanoramaConfig.MAX_PANORAMA_RESOLUTION)
        PanoramaConfig.save()
        val r = PanoramaConfig.panoramaResolution
        message(source, Text.translatable("message.daily_menu_panoramas.size_set", r, r))
    }

    private fun savedPath(client: MinecraftClient, file: java.io.File): String = try {
        client.gameDirectory.toPath().relativize(file.toPath()).toString().replace('\\', '/')
    } catch (_: Exception) {
        file.name
    }

    private fun message(source: FabricClientCommandSource, text: net.minecraft.text.Text) {
        source.sendFeedback(Text.literal("\u00a76[DMP]\u00a7r ").append(text))
    }

    private fun stamp(): String =
        java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))
}
*///?}