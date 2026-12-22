package net.swilia.dailymenupanoramas.client

import net.fabricmc.loader.api.FabricLoader
import net.minecraft.util.Identifier
import org.slf4j.LoggerFactory
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

object PolyPlusLobbyBridge {
    private const val MOD_ID = "daily_menu_panoramas"
    private const val POLYPLUS_ID = "polyplus"
    private const val ORIGIN_PARTY = "party"
    private const val DMP_PREFIX = "dmp:"
    private const val DMP_LABEL = "Daily Menu Panoramas"
    private const val DMP_WORLD_NAME = "Daily Menu Panoramas"
    private val LOGGER = LoggerFactory.getLogger("DailyMenuPanoramas")

    var lastSceneFolder: File? = null
        private set

    fun isPresent(): Boolean = FabricLoader.getInstance().isModLoaded(POLYPLUS_ID)

    fun prime() {
        if (!isPresent()) return
        try {
            onPanoramaChosen(PanoramaLogic.getPanoramaId())
        } catch (e: Exception) {
            LOGGER.warn("Early PolyPlus lobby prime failed", e)
        }
    }

    fun currentPanoramaBase(): String? = try {
        panoramaBase(PanoramaLogic.getPanoramaId())
    } catch (_: Exception) {
        null
    }

    fun scenesFolder(): File =
        FabricLoader.getInstance().gameDir.resolve("polyplus").resolve("lobby").resolve("scenes").toFile()

    fun cacheRootFolder(): File = cacheRoot().toFile()

    fun scenesOutputRoot(): File =
        FabricLoader.getInstance().configDir.resolve("daily_menu_panoramas").resolve("scenes").toFile()

    fun panoramasRoot(): File =
        FabricLoader.getInstance().configDir.resolve("daily_menu_panoramas").resolve("panoramas").toFile()

    fun currentSceneFolder(): File? {
        val base = currentPanoramaBase() ?: return null
        return cacheSceneFile(base).parent?.toFile()
    }

    fun onPanoramaChosen(panoramaId: Identifier?) {
        if (!isPresent()) return
        if (panoramaId == null || panoramaId.namespace != MOD_ID) {
            clearDmp()
            return
        }
        val base = panoramaBase(panoramaId)
        val target = cacheSceneFile(base)
        val bundled = classScene(base) ?: classSceneFallback()
        if (bundled != null) {
            try {
                Files.createDirectories(target.parent)
                bundled.use { Files.copy(it, target, StandardCopyOption.REPLACE_EXISTING) }
            } catch (e: Exception) {
                LOGGER.warn("Could not extract bundled lobby scene for {}", panoramaId, e)
                return
            }
        } else if (!Files.isRegularFile(target)) {
            clearDmp()
            return
        }
        SceneVersionAdapter.adaptFile(target)
        applyScene(base, target)
    }

    fun captureScene(): Boolean {
        if (!isPresent()) return false
        return try {
            val clazz = Class.forName("org.polyfrost.polyplus.client.lobby.LobbyCapture")
            val instance = clazz.getField("INSTANCE").get(null)
            clazz.getMethod("captureSpot").invoke(instance)
            true
        } catch (e: Exception) {
            LOGGER.warn("PolyPlus captureSpot failed", e)
            false
        }
    }

    fun newestSceneSince(since: Long): File? {
        val dir = FabricLoader.getInstance().gameDir.resolve("polyplus").resolve("lobby").resolve("scenes").toFile()
        val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".nbt.gz") } ?: return null
        return files.filter { it.lastModified() >= since }.maxByOrNull { it.lastModified() }
    }

    fun bindSceneFile(scene: File): Boolean {
        val base = currentPanoramaBase() ?: return false
        val target = cacheSceneFile(base)
        return try {
            Files.createDirectories(target.parent)
            Files.copy(scene.toPath(), target, StandardCopyOption.REPLACE_EXISTING)
            SceneVersionAdapter.adaptFile(target)
            applyScene(base, target)
            val stamp = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))
            val outDir = scenesOutputRoot().toPath().resolve(stamp)
            Files.createDirectories(outDir)
            Files.copy(target, outDir.resolve("scene.nbt.gz"), StandardCopyOption.REPLACE_EXISTING)
            lastSceneFolder = outDir.toFile()
            true
        } catch (e: Exception) {
            LOGGER.warn("Could not bind lobby scene", e)
            false
        }
    }

    fun yieldPolyPlusPanorama() {
        if (!isPresent()) return
        try {
            val clazz = Class.forName("org.polyfrost.polyplus.client.gui.panorama.CustomPanorama")
            val field = clazz.getDeclaredField("packOverride").apply { isAccessible = true }
            field.set(null, true)
        } catch (_: Exception) {
        }
    }

    private fun classScene(base: String): java.io.InputStream? =
        PolyPlusLobbyBridge::class.java.getResourceAsStream("/assets/$MOD_ID/$base/lobby/scene.nbt.gz")

    private fun classSceneFallback(): java.io.InputStream? =
        PolyPlusLobbyBridge::class.java.getResourceAsStream("/assets/$MOD_ID/lobby/scene.nbt.gz")

    private fun panoramaBase(id: Identifier): String {
        val p = id.path
        return when {
            p.endsWith("/panorama") -> p.removeSuffix("/panorama")
            p.endsWith("_0.png") -> p.removeSuffix("_0.png")
            else -> p
        }
    }

    private fun cacheRoot(): Path =
        FabricLoader.getInstance().configDir.resolve("daily_menu_panoramas").resolve("lobby_cache")

    private fun cacheSceneFile(base: String): Path {
        val key = base.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return cacheRoot().resolve(key).resolve("scene.nbt.gz")
    }

    private fun lobbyDataVersion(): Int = try {
        val clazz = Class.forName("org.polyfrost.polyplus.client.lobby.LobbySnapshot")
        val instance = clazz.getField("INSTANCE").get(null)
        clazz.getMethod("getDataVersion").invoke(instance) as Int
    } catch (_: Exception) {
        0
    }

    private fun buildEntry(id: String, file: String, dataVersion: Int): Any {
        val clazz = Class.forName("org.polyfrost.polyplus.client.lobby.LobbySceneEntry")
        val ctor = clazz.constructors.firstOrNull { it.parameterCount == 23 }
            ?: throw IllegalStateException("LobbySceneEntry constructor (23 params) not found")
        val bytes = File(file).length()
        return ctor.newInstance(
            id,
            file,
            "daily_menu_panoramas",
            DMP_LABEL,
            "minecraft:plains",
            6000L,
            0.0,
            System.currentTimeMillis(),
            bytes,
            0,
            0,
            dataVersion,
            ORIGIN_PARTY,
            emptyList<Any>(),
            "",
            null,
            true,
            "outdoor",
            true,
            null,
            "",
            false,
            DMP_WORLD_NAME,
        )
    }

    private fun storeInstance(): Any {
        val storeClass = Class.forName("org.polyfrost.polyplus.client.lobby.LobbySceneStore")
        val store = storeClass.getField("INSTANCE").get(null)
        storeClass.getMethod("getScenes").invoke(store)
        return store
    }

    private fun stateClass(): Class<*> =
        Class.forName("org.polyfrost.polyplus.client.lobby.LobbySceneStore\$State")

    private fun stateCtor(): java.lang.reflect.Constructor<*> = stateClass().getConstructor(
        java.util.List::class.java,
        java.lang.Boolean.TYPE,
        String::class.java,
        java.util.Map::class.java,
        java.util.Map::class.java,
        String::class.java,
        String::class.java,
        java.util.Map::class.java,
    ).apply { isAccessible = true }

    private fun sm(type: Class<*>, name: String): java.lang.reflect.Method =
        type.getMethod(name).apply { isAccessible = true }

    private fun applyScene(base: String, file: Path) {
        try {
            val id = DMP_PREFIX + base
            val entry = buildEntry(id, file.toAbsolutePath().toString(), lobbyDataVersion())
            // Add it inside of Polyfrost scenes and most cases fallback to User's My Scenes when something goes wrong
            val asBundled = registerBundled(entry)
            val storeClass = Class.forName("org.polyfrost.polyplus.client.lobby.LobbySceneStore")
            val store = storeInstance()
            val stateType = stateClass()
            val getState = storeClass.getDeclaredMethod("getState").apply { isAccessible = true }
            val setState = storeClass.getDeclaredMethod("setState", stateType).apply { isAccessible = true }
            val state = getState.invoke(store)
            val scenes = ArrayList((sm(stateType, "getScenes").invoke(state) as List<*>).filterNotNull())
            val stripped = scenes.removeAll { (it.javaClass.getMethod("getId").invoke(it) as String).startsWith(DMP_PREFIX) }
            if (!asBundled) scenes.add(entry)
            if (stripped || !asBundled) {
                val newState = stateCtor().newInstance(
                    scenes,
                    sm(stateType, "getCapture").invoke(state),
                    (sm(stateType, "getPinned").invoke(state) as String? ?: ""),
                    sm(stateType, "getServers").invoke(state),
                    sm(stateType, "getServerPolicies").invoke(state),
                    (sm(stateType, "getMode").invoke(state) as String),
                    sm(stateType, "getLastWorld").invoke(state),
                    sm(stateType, "getServerScenes").invoke(state),
                )
                setState.invoke(store, newState)
            }
            LOGGER.info(
                "Injected DMP lobby scene for {} ({})",
                base,
                if (asBundled) "listed under Polyfrost scenes" else "bundled unavailable, listed under own scenes",
            )
        } catch (e: Exception) {
            LOGGER.warn("Could not inject lobby scene for {}", base, e)
        }
    }

    private fun clearDmp() {
        if (!isPresent()) return
        unregisterBundled()
        try {
            val storeClass = Class.forName("org.polyfrost.polyplus.client.lobby.LobbySceneStore")
            val store = storeInstance()
            val stateType = stateClass()
            val getState = storeClass.getDeclaredMethod("getState").apply { isAccessible = true }
            val setState = storeClass.getDeclaredMethod("setState", stateType).apply { isAccessible = true }
            val state = getState.invoke(store)
            val all = (sm(stateType, "getScenes").invoke(state) as List<*>).filterNotNull()
            val filtered = all.filterNot { (it.javaClass.getMethod("getId").invoke(it) as String).startsWith(DMP_PREFIX) }
            val pinned = sm(stateType, "getPinned").invoke(state) as String?
            val newPinned = if (pinned != null && pinned.startsWith(DMP_PREFIX)) null else pinned
            val mode = sm(stateType, "getMode").invoke(state) as String
            val newMode = if (mode == "PICK" && newPinned == null) "AUTOMATIC" else mode
            if (filtered.size == all.size && newPinned == pinned && newMode == mode) return
            val newState = stateCtor().newInstance(
                filtered,
                sm(stateType, "getCapture").invoke(state),
                newPinned,
                sm(stateType, "getServers").invoke(state),
                sm(stateType, "getServerPolicies").invoke(state),
                newMode,
                sm(stateType, "getLastWorld").invoke(state),
                sm(stateType, "getServerScenes").invoke(state),
            )
            setState.invoke(store, newState)
        } catch (_: Exception) {
        }
    }

    private fun entryId(entry: Any?): String? = try {
        if (entry == null) null else entry.javaClass.getMethod("getId").invoke(entry) as? String
    } catch (_: Exception) {
        null
    }

    private fun bundledField(): java.lang.reflect.Field =
        Class.forName("org.polyfrost.polyplus.client.lobby.LobbySceneStore")
            .getDeclaredField("BUNDLED").apply { isAccessible = true }

    private fun registerBundled(entry: Any): Boolean {
        return try {
            val field = bundledField()
            val current = (field.get(null) as? List<*>) ?: emptyList<Any?>()
            val list = ArrayList<Any?>()
            for (e in current) {
                val id = entryId(e) ?: continue
                if (!id.startsWith(DMP_PREFIX)) list.add(e)
            }
            list.add(entry)
            setStaticFinal(field, list)
            true
        } catch (e: Exception) {
            LOGGER.warn("Could not register DMP scene as bundled", e)
            false
        }
    }

    private fun unregisterBundled() {
        try {
            val field = bundledField()
            val current = (field.get(null) as? List<*>) ?: return
            val list = ArrayList<Any?>()
            for (e in current) {
                if (entryId(e)?.startsWith(DMP_PREFIX) == true) continue
                list.add(e)
            }
            setStaticFinal(field, list)
        } catch (_: Exception) {
        }
    }

    private fun setStaticFinal(field: java.lang.reflect.Field, value: Any?) {
        try {
            field.set(null, value)
            return
        } catch (_: Exception) {
        }
        val unsafeClass = Class.forName("sun.misc.Unsafe")
        val unsafe = unsafeClass.getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null)
        val base = unsafeClass.getMethod("staticFieldBase", java.lang.reflect.Field::class.java).invoke(unsafe, field)
        val offset = unsafeClass.getMethod("staticFieldOffset", java.lang.reflect.Field::class.java).invoke(unsafe, field) as Long
        val putObject = unsafeClass.getMethod("putObject", Any::class.java, java.lang.Long.TYPE, Any::class.java)
        putObject.invoke(unsafe, base, offset, value)
        LOGGER.info("Replaced static-final {} via Unsafe", field.name)
    }
}