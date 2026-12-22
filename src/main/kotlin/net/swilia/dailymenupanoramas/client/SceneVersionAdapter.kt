package net.swilia.dailymenupanoramas.client

//? if <26.1 {

import net.minecraft.SharedConstants
import net.minecraft.nbt.NbtCompound
import net.minecraft.nbt.NbtElement
import net.minecraft.nbt.NbtIo
import net.minecraft.nbt.NbtList
import net.minecraft.nbt.NbtSizeTracker
import net.minecraft.registry.Registries
import net.minecraft.util.Identifier
import org.slf4j.LoggerFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.nio.file.Path

object SceneVersionAdapter {
    private val LOGGER = LoggerFactory.getLogger("DailyMenuPanoramas")

    private val targetPaths: List<String> by lazy {
        Registries.BLOCK.getIds().map { it.path }.sorted()
    }

    private val RENAMES: Map<String, String> = mapOf(
        "minecraft:grass" to "minecraft:short_grass",
        "minecraft:grass_path" to "minecraft:dirt_path",
        "minecraft:sign" to "minecraft:oak_sign",
        "minecraft:wall_sign" to "minecraft:oak_wall_sign",
    )

    private val SHAPE_SUFFIXES: List<String> = listOf(
        "_wall_hanging_sign", "_hanging_sign", "_wall_sign", "_sign",
        "_fence_gate", "_pressure_plate", "_trapdoor", "_stairs", "_slab",
        "_wall", "_fence", "_pane", "_carpet", "_concrete_powder", "_concrete",
        "_glazed_terracotta", "_terracotta", "_leaves", "_planks", "_log",
        "_wood", "_sapling", "_wool", "_button", "_door", "_bars", "_chain", "_bed",
    )

    fun adaptFile(file: Path) {
        if (!Files.isRegularFile(file)) return
        try {
            val original = Files.readAllBytes(file)
            val adapted = adaptBytes(original) ?: return
            if (!adapted.contentEquals(original)) {
                Files.write(file, adapted)
                LOGGER.info("Adapted lobby scene {} for version {}", file.fileName, currentVersion())
            }
        } catch (e: Exception) {
            LOGGER.warn("Could not adapt lobby scene {}", file.fileName, e)
        }
    }

    //? if <1.21.6 {
    private fun currentVersion(): String = SharedConstants.getGameVersion().getName()
    //?} else {
    /*private fun currentVersion(): String = SharedConstants.getGameVersion().name()
    *///?}

    private fun currentDataVersion(): Int = SharedConstants.WORLD_VERSION

    private fun adaptBytes(bytes: ByteArray): ByteArray? {
        val root = NbtIo.readCompressed(ByteArrayInputStream(bytes), NbtSizeTracker.ofUnlimitedBytes())
        var changed = false

        val version = currentVersion()
        val dataVersion = currentDataVersion()
        if (root.getString("game_version", "") != version) {
            root.putString("game_version", version)
            changed = true
        }
        if (root.getInt("data_version", 0) != dataVersion) {
            root.putInt("data_version", dataVersion)
            changed = true
        }

        val packs = root.getList("packs").orElse(null)
        if (packs != null && !packs.isEmpty()) {
            root.put("packs", NbtList())
            changed = true
        }

        if (adaptCompound(root)) changed = true
        if (adaptEntities(root)) changed = true

        if (!changed) return null
        val out = ByteArrayOutputStream()
        NbtIo.writeCompressed(root, out)
        return out.toByteArray()
    }

    private fun adaptCompound(compound: NbtCompound): Boolean {
        var changed = false
        for (key in compound.getKeys().toList()) {
            when (val child = compound.get(key)) {
                is NbtCompound -> if (adaptCompound(child)) changed = true
                is NbtList -> if (adaptList(key, child)) changed = true
                else -> {}
            }
        }
        return changed
    }

    private fun adaptList(key: String, list: NbtList): Boolean {
        var changed = false
        if (key == "palette") {
            for (i in 0 until list.size) {
                val entry = list.get(i)
                if (entry is NbtCompound && adaptPaletteEntry(entry)) changed = true
            }
            return changed
        }
        for (i in 0 until list.size) {
            when (val child = list.get(i)) {
                is NbtCompound -> if (adaptCompound(child)) changed = true
                is NbtList -> if (adaptList(key, child)) changed = true
                else -> {}
            }
        }
        return changed
    }

    private fun adaptPaletteEntry(entry: NbtCompound): Boolean {
        if (!entry.contains("Name")) return false
        val rawName = entry.getString("Name", "")
        if (rawName == "minecraft:air") return false
        var name = rawName
        var changed = false
        if (!isValidBlock(rawName)) {
            val resolved = resolve(rawName) ?: "minecraft:air"
            entry.putString("Name", resolved)
            name = resolved
            changed = true
            if (resolved == "minecraft:air") {
                entry.remove("Properties")
                return true
            }
        }
        val id = Identifier.tryParse(name) ?: return changed
        val block = Registries.BLOCK.get(id) ?: return changed
        if (!entry.contains("Properties")) return changed
        val props = entry.getCompoundOrEmpty("Properties")
        if (props.getKeys().isEmpty()) return changed
        val stateManager = block.stateManager
        for (propKey in props.getKeys().toList()) {
            if (stateManager.getProperty(propKey) == null) {
                props.remove(propKey)
                changed = true
            }
        }
        if (props.getKeys().isEmpty()) {
            entry.remove("Properties")
            changed = true
        }
        return changed
    }

    private fun isValidBlock(raw: String): Boolean {
        val id = Identifier.tryParse(raw) ?: return false
        return Registries.BLOCK.containsId(id)
    }

    private fun resolve(raw: String): String? {
        val id = Identifier.tryParse(raw) ?: return null
        if (id.namespace != "minecraft") return null
        RENAMES[raw]?.let { alias -> if (isValidBlock(alias)) return alias }
        return familyFallback(id.path)
    }

    private fun familyFallback(path: String): String? {
        val suffix = SHAPE_SUFFIXES.firstOrNull { path.endsWith(it) } ?: return null
        val candidate = targetPaths.firstOrNull { it.endsWith(suffix) } ?: return null
        return "minecraft:$candidate"
    }

    private fun adaptEntities(root: NbtCompound): Boolean {
        val list = root.getList("entities").orElse(null) ?: return false
        if (list.isEmpty()) return false
        val kept = NbtList()
        var changed = false
        for (i in 0 until list.size) {
            val entry = list.get(i) as? NbtCompound
            if (entry == null) {
                kept.add(kept.size, list.get(i) as NbtElement)
                continue
            }
            val id = Identifier.tryParse(entry.getString("id", ""))
            if (id != null && Registries.ENTITY_TYPE.containsId(id)) {
                kept.add(kept.size, entry)
            } else {
                changed = true
            }
        }
        if (changed) root.put("entities", kept)
        return changed
    }
}
//?} else {
/*object SceneVersionAdapter {
    fun adaptFile(file: java.nio.file.Path) {}
}
*///?}