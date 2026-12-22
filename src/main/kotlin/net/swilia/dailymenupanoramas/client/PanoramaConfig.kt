package net.swilia.dailymenupanoramas.client

import com.google.gson.GsonBuilder
import net.fabricmc.loader.api.FabricLoader
import java.io.File
import java.io.FileReader
import java.io.FileWriter

object PanoramaConfig {
    private val configFile: File = FabricLoader.getInstance().configDir.resolve("daily_menu_panoramas.json").toFile()
    private val gson = GsonBuilder().setPrettyPrinting().create()

    var shouldBeRandomInsteadOfOneAtAday: Boolean = false
    var periodic: String = "daily"
    var resourcePackMode: String = "disabled"
    var captureVisibility: String = "none"
    var disableSeasonEvents: Boolean = false
    var panoramaResolution: Int = 1024
    var crashReportingEnabled: Boolean = false
    var crashReportingPromptShown: Boolean = false

    val VALID_PERIODS: List<String> = listOf("daily", "weekly", "monthly")
    val VALID_RESOURCE_PACK_MODES: List<String> = listOf("random", "always", "always_active", "only_active", "disabled")
    val VALID_CAPTURE_VISIBILITIES: List<String> = listOf("players", "entities", "both", "none")
    val MIN_PANORAMA_RESOLUTION: Int = 256
    val MAX_PANORAMA_RESOLUTION: Int = 4096

    fun load() {
        if (configFile.exists()) {
            try {
                FileReader(configFile).use { reader ->
                    val data = gson.fromJson(reader, ConfigData::class.java)
                    shouldBeRandomInsteadOfOneAtAday = data.shouldBeRandomInsteadOfOneAtAday
                    periodic = data.periodic?.takeIf { it in VALID_PERIODS } ?: "daily"
                    resourcePackMode = data.resourcePackMode?.takeIf { it in VALID_RESOURCE_PACK_MODES } ?: "disabled"
                    captureVisibility = data.captureVisibility?.takeIf { it in VALID_CAPTURE_VISIBILITIES } ?: "none"
                    disableSeasonEvents = data.disableSeasonEvents ?: false
                    panoramaResolution = (data.panoramaResolution ?: 1024).coerceIn(MIN_PANORAMA_RESOLUTION, MAX_PANORAMA_RESOLUTION)
                    crashReportingEnabled = data.crashReportingEnabled ?: false
                    crashReportingPromptShown = data.crashReportingPromptShown ?: false
                }
            } catch (e: Exception) {
                e.printStackTrace()
                save()
            }
        } else {
            save()
        }
    }

    fun save() {
        try {
            FileWriter(configFile).use { writer ->
                val data = ConfigData(
                    shouldBeRandomInsteadOfOneAtAday,
                    periodic,
                    resourcePackMode,
                    captureVisibility,
                    disableSeasonEvents,
                    panoramaResolution,
                    crashReportingEnabled,
                    crashReportingPromptShown
                )
                gson.toJson(data, writer)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private data class ConfigData(
        val shouldBeRandomInsteadOfOneAtAday: Boolean,
        val periodic: String? = "daily",
        val resourcePackMode: String? = "disabled",
        val captureVisibility: String? = "none",
        val disableSeasonEvents: Boolean? = false,
        val panoramaResolution: Int? = 1024,
        val crashReportingEnabled: Boolean? = false,
        val crashReportingPromptShown: Boolean? = false
    )
}