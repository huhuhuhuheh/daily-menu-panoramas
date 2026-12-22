package net.swilia.dailymenupanoramas.client

import io.sentry.Sentry
import io.sentry.SentryOptions
import org.apache.logging.log4j.LogManager

object Telemetry {
    private val LOGGER = LogManager.getLogger("DailyMenuPanoramasTelemetry")

    fun telemetryMarkdownName(language: String?): String {
        val lang = language?.lowercase()?.replace('-', '_')
        return if (lang.isNullOrEmpty() || lang == "en_us") "telemetry.md" else "telemetry_$lang.md"
    }

    @Volatile
    private var initialized = false

    private fun dsn(): String? {
        val fromRes = loadDsnResource()
        if (!fromRes.isNullOrBlank()) return fromRes.trim()
        val fromEnv = System.getenv("DMP_SENTRY_DSN") ?: System.getenv("SENTRY_DSN")
        return fromEnv?.takeIf { it.isNotBlank() }?.trim()
    }

    private fun loadDsnResource(): String? {
        return try {
            val stream = this.javaClass.classLoader.getResourceAsStream("assets/daily_menu_panoramas/sentry_dsn.txt") ?: return null
            stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (_: Throwable) {
            null
        }
    }

    fun initIfEnabled() {
        if (!PanoramaConfig.crashReportingEnabled) {
            LOGGER.info("Crash reporting disabled by user")
            return
        }
        val dsn = dsn()
        if (dsn == null) {
            LOGGER.info("Sentry DSN not set (build resource or env)")
            return
        }
        if (initialized) return
        try {
            Sentry.init { options: SentryOptions ->
                options.setDsn(dsn)
                options.setSendDefaultPii(false)
                options.setAttachServerName(false)
                options.setEnvironment("production")
                options.setRelease("daily-menu-panoramas@" + modVersion())
                options.setBeforeSend(SentryOptions.BeforeSendCallback { event, _ ->
                    val ownCode = event.exceptions?.any { ex ->
                        ex.stacktrace?.frames?.any { frame ->
                            (frame.module ?: "").startsWith("net.swilia.dailymenupanoramas") ||
                                (frame.filename ?: "").contains("dailymenupanoramas", true)
                        } == true
                    } == true
                    if (!ownCode) {
                        null
                    } else {
                        event.message?.let { msg -> msg.message = Sanitizer.sanitize(msg.message) ?: "" }
                        event.exceptions?.forEach { ex ->
                            ex.value = Sanitizer.sanitize(ex.value) ?: ""
                            ex.stacktrace?.frames?.forEach { frame ->
                                frame.absPath = Sanitizer.sanitize(frame.absPath)
                                frame.filename = Sanitizer.sanitize(frame.filename) ?: ""
                                frame.module = Sanitizer.sanitize(frame.module)
                            }
                        }
                        event.breadcrumbs?.forEach { crumb ->
                            crumb.message = Sanitizer.sanitize(crumb.message) ?: ""
                            crumb.data?.let { data ->
                                val cleaned = LinkedHashMap<String, Any?>()
                                for ((k, v) in data) {
                                    cleaned[k] = when (v) {
                                        is String -> Sanitizer.sanitize(v) ?: v
                                        else -> v
                                    }
                                }
                                crumb.data?.clear()
                                crumb.data?.putAll(cleaned)
                            }
                        }
                        event.transaction = Sanitizer.sanitize(event.transaction) ?: ""
                        sanitizeMapStrings(event.extras)
                        sanitizeObjectMap(event.contexts as? MutableMap<*, *>)
                        try { sanitizeObjectMap(event.request?.headers as? MutableMap<*, *>) } catch (_: Throwable) {}
                        try {
                            event.request?.data?.let { d ->
                                when (d) {
                                    is String -> event.request?.data = Sanitizer.sanitize(d) ?: d
                                    is Map<*, *> -> sanitizeObjectMap(d)
                                    else -> {}
                                }
                            }
                        } catch (_: Throwable) {}
                        try { event.serverName = null } catch (_: Throwable) {}
                        try { event.user?.geo = null } catch (_: Throwable) {}
                        try { event.user?.ipAddress = null } catch (_: Throwable) {}
                        event
                    }
                })
            }
            Sentry.configureScope { scope ->
                scope.setTag("minecraft_version", gameVersion())
                scope.setTag("java_version", System.getProperty("java.version") ?: "unknown")
            }
            initialized = true
            LOGGER.info("Telemetry shall be spawned")
        } catch (e: Exception) {
            LOGGER.warn("Failed to init telemetry", e)
        }
    }

    fun captureException(t: Throwable) {
        if (!PanoramaConfig.crashReportingEnabled) return
        if (!initialized) initIfEnabled()
        if (!initialized) return
        try {
            Sentry.captureException(t)
        } catch (e: Exception) {
            LOGGER.warn("Failed to send telemetry event", e)
        }
    }

    fun testSend(): Boolean {
        if (!PanoramaConfig.crashReportingEnabled) return false
        if (!initialized) initIfEnabled()
        if (!initialized) return false
        return try {
            Sentry.captureException(RuntimeException("Daily Menu Panoramas telemetry test " + System.currentTimeMillis()))
            true
        } catch (e: Exception) {
            LOGGER.warn("Telemetry test failed", e)
            false
        }
    }

    private fun modVersion(): String =
        net.fabricmc.loader.api.FabricLoader.getInstance()
            .getModContainer("daily_menu_panoramas")
            .map { it.metadata.version.friendlyString }
            .orElse("unknown")

    private fun gameVersion(): String =
        net.fabricmc.loader.api.FabricLoader.getInstance()
            .getModContainer("minecraft")
            .map { it.metadata.version.friendlyString }
            .orElse("unknown")

    fun invalidate() {
        initialized = false
        try {
            Sentry.close()
        } catch (_: Throwable) {
        }
    }

    private fun sanitizeMapStrings(map: MutableMap<String, Any>?) {
        if (map == null) return
        val keys = map.keys.toList()
        for (k in keys) {
            val v = map[k]
            when (v) {
                is String -> map[k] = Sanitizer.sanitize(v) ?: v
                is Map<*, *> -> sanitizeObjectMap(v)
            }
        }
    }

    private fun sanitizeObjectMap(map: Map<*, *>?) {
        if (map !is MutableMap<*, *>) return
        @Suppress("UNCHECKED_CAST")
        val m = map as MutableMap<Any?, Any?>
        val keys = m.keys.toList()
        for (k in keys) {
            val v = m[k]
            when (v) {
                is String -> m[k] = Sanitizer.sanitize(v) ?: v
                is Map<*, *> -> sanitizeObjectMap(v)
            }
        }
    }
}