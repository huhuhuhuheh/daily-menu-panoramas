package net.swilia.dailymenupanoramas.client

import java.io.File
import java.net.InetAddress
import java.net.NetworkInterface

object Sanitizer {

    @Volatile
    private var cached: List<Pair<String, String>>? = null

    @Synchronized
    fun invalidate() {
        cached = null
    }

    @Synchronized
    fun sanitize(input: String?): String? {
        if (input == null || input.isEmpty()) return input
        var out: String = input
        for ((needle, token) in replacements()) {
            if (token.contains(needle, ignoreCase = true)) continue
            if (needle.length < 4) {
                if (containsWord(out, needle)) {
                    out = replaceWord(out, needle, token)
                }
            } else {
                if (out.contains(needle, ignoreCase = true)) {
                    out = out.replace(needle, token, ignoreCase = true)
                }
            }
        }
        return patterns(out)
    }

    private fun containsWord(haystack: String, needle: String): Boolean {
        if (needle.isEmpty()) return false
        var start = 0
        while (true) {
            val idx = haystack.indexOf(needle, start, ignoreCase = true)
            if (idx < 0) return false
            val before = if (idx == 0) ' ' else haystack[idx - 1]
            val afterIdx = idx + needle.length
            val after = if (afterIdx >= haystack.length) ' ' else haystack[afterIdx]
            if (!isIdentChar(before) && !isIdentChar(after)) return true
            start = idx + 1
        }
    }

    private fun replaceWord(haystack: String, needle: String, token: String): String {
        if (needle.isEmpty()) return haystack
        val sb = StringBuilder()
        var start = 0
        while (true) {
            val idx = haystack.indexOf(needle, start, ignoreCase = true)
            if (idx < 0) {
                sb.append(haystack.substring(start))
                break
            }
            val before = if (idx == 0) ' ' else haystack[idx - 1]
            val afterIdx = idx + needle.length
            val after = if (afterIdx >= haystack.length) ' ' else haystack[afterIdx]
            sb.append(haystack.substring(start, idx))
            if (!isIdentChar(before) && !isIdentChar(after)) {
                sb.append(token)
            } else {
                sb.append(haystack.substring(idx, afterIdx))
            }
            start = afterIdx
        }
        return sb.toString()
    }

    private fun isIdentChar(c: Char): Boolean =
        c.isLetterOrDigit() || c == '_' || c == '-' || c == '.' || c == '@'

    private fun patterns(input: String): String {
        var out = input
        out = out.replace(Regex("(?i)\\b[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\b"), "[uuid]")
        out = out.replace(Regex("(?i)\\b((?:fe80|fd[0-9a-f]{0,2}):)(?::[0-9a-f]{0,4}){0,7}(?:%[a-z0-9]+)?\\b"), "[ip]")
        out = out.replace(Regex("(?i)\\b::1\\b"), "[ip]")
        out = out.replace(Regex("(?i)\\b(?:[0-9a-f]{1,4}:){2,7}[0-9a-f]{1,4}\\b"), "[ip]")
        out = out.replace(Regex("(?i)\\b(?:[0-9a-f]{1,4}:){1,7}:\\b"), "[ip]")
        out = out.replace(Regex("(?i)\\b:(?::[0-9a-f]{1,4}){1,7}\\b"), "[ip]")
        out = out.replace(Regex("(?<!\\d)(?:(?:25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)\\.){3}(?:25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)(?!\\d)"), "[ip]")
        out = out.replace(Regex("(?i)\\b(?:[0-9a-f]{2}[:-]){5}[0-9a-f]{2}\\b"), "[mac]")
        out = out.replace(Regex("(?i)\\bS-1-5-\\d+(?:-\\d+){1,5}\\b"), "[sid]")
        out = out.replace(Regex("(?i)\\b[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}\\b"), "[email]")
        out = out.replace(Regex("(?i)[A-Z]:\\\\Users\\\\[^\\\\\\s\"']+"), "[user]")
        out = out.replace(Regex("(?i)[A-Z]:\\\\[^\\\\\\s\"']*\\\\AppData\\\\[^\\\\\\s\"']+"), "[appdata]")
        out = out.replace(Regex("/Users/[^\\s/\"']+"), "[user]")
        out = out.replace(Regex("/home/[^\\s/\"']+"), "[user]")
        out = out.replace(Regex("/private/var/folders/[^\\s\"']+"), "[temp]")
        out = out.replace(Regex("(?<!\\w)~[\\\\/][^\\s\"']+"), "[home]")
        out = out.replace(Regex("(?i)\\b[a-z0-9-]+(?:\\.(?:local|lan|home|internal|localdomain|intranet))\\b"), "[host]")
        out = out.replace(Regex("(?i)\\bbearer\\s+[a-zA-Z0-9._~\\-+/=]+\\b"), "Bearer [redacted]")
        out = out.replace(Regex("(?i)\\beyJ[a-zA-Z0-9_-]{10,}\\.[a-zA-Z0-9_-]{10,}\\.[a-zA-Z0-9_-]{10,}\\b"), "[jwt]")
        out = out.replace(
            Regex("(?i)(\"?(?:password|passwd|pwd|token|secret|api[_-]?key|apikey|dsn|session|access[_-]?token|refresh[_-]?token|client[_-]?secret|xuid|access[_-]?key)\"?)\\s*[=:]\\s*\"[^\"]+\""),
            "\$1=[redacted]"
        )
        out = out.replace(
            Regex("(?i)(\"?(?:password|passwd|pwd|token|secret|api[_-]?key|apikey|dsn|session|access[_-]?token|refresh[_-]?token|client[_-]?secret|xuid|access[_-]?key)\"?)\\s*[=:]\\s*'[^']+'"),
            "\$1=[redacted]"
        )
        out = out.replace(
            Regex("(?i)(\"?(?:password|passwd|pwd|token|secret|api[_-]?key|apikey|dsn|session|access[_-]?token|refresh[_-]?token|client[_-]?secret|xuid|access[_-]?key)\"?)\\s*[=:]\\s*\\S+"),
            "\$1=[redacted]"
        )
        return out
    }

    @Synchronized
    private fun replacements(): List<Pair<String, String>> {
        cached?.let { return it }

        val values = LinkedHashMap<String, String>()

        fun add(value: String?, token: String) {
            val cleaned = value?.trim()?.trimEnd('/', '\\')
            if (!cleaned.isNullOrEmpty() && cleaned.length >= 2 && !cleaned.equals(token, true)) {
                values.putIfAbsent(cleaned, token)
            }
        }

        fun addPath(value: String?, token: String) {
            add(value, token)
            if (!value.isNullOrEmpty()) {
                add(value.replace('\\', '/'), token)
                add(value.replace('/', '\\'), token)
            }
        }

        fun addList(value: String?, token: String) {
            if (value.isNullOrEmpty()) return
            for (part in value.split(File.pathSeparatorChar)) addPath(part, token)
        }

        add(System.getProperty("user.name"), "[user]")
        add(System.getenv("USERNAME"), "[user]")
        add(System.getenv("USER"), "[user]")
        add(System.getenv("LOGNAME"), "[user]")
        addPath(System.getProperty("user.home"), "[home]")
        addPath(System.getenv("HOME"), "[home]")
        addPath(System.getenv("USERPROFILE"), "[home]")
        addPath(System.getProperty("java.io.tmpdir"), "[temp]")
        addPath(System.getenv("TEMP"), "[temp]")
        addPath(System.getenv("TMP"), "[temp]")
        addPath(System.getenv("TMPDIR"), "[temp]")
        addPath(System.getProperty("user.dir"), "[cwd]")
        addPath(System.getenv("PWD"), "[cwd]")
        add(System.getenv("COMPUTERNAME"), "[host]")
        add(System.getenv("HOSTNAME"), "[host]")
        try {
            add(InetAddress.getLocalHost().hostName, "[host]")
        } catch (_: Throwable) {
        }

        addList(System.getProperty("java.class.path"), "[path]")
        addList(System.getProperty("java.library.path"), "[path]")
        addPath(System.getProperty("java.home"), "[java]")
        addPath(System.getProperty("sun.boot.library.path"), "[java]")
        add(System.getProperty("sun.java.command"), "[cmd]")

        val home = System.getProperty("user.home")
        if (!home.isNullOrEmpty()) {
            add(File(home).name, "[user]")
        }

        val os = System.getProperty("os.name", "").lowercase()
        when {
            os.contains("win") -> {
                addPath(System.getenv("APPDATA"), "[appdata]")
                addPath(System.getenv("LOCALAPPDATA"), "[localappdata]")
                addPath(System.getenv("PROGRAMDATA"), "[programdata]")
                addPath(System.getenv("ALLUSERSPROFILE"), "[programdata]")
                addPath(System.getenv("WINDIR"), "[windir]")
                addPath(System.getenv("SYSTEMROOT"), "[windir]")
                addPath(System.getenv("OneDrive"), "[onedrive]")
                addPath(System.getenv("PROGRAMFILES"), "[programfiles]")
                addPath(System.getenv("ProgramFiles(x86)"), "[programfiles]")
                addPath(System.getenv("PUBLIC"), "[public]")
            }
            os.contains("mac") -> {
                val homeDir = System.getProperty("user.home") ?: ""
                addPath("$homeDir/Library/Application Support", "[appdata]")
                addPath("$homeDir/Library/Caches", "[cache]")
                addPath("$homeDir/Library/Logs", "[logs]")
                addPath("$homeDir/Library/Preferences", "[preferences]")
                addPath("$homeDir/Library/Containers", "[containers]")
                addPath("/private/var/folders", "[temp]")
            }
            else -> {
                addPath(System.getenv("XDG_CONFIG_HOME"), "[appdata]")
                addPath(System.getenv("XDG_DATA_HOME"), "[data]")
                addPath(System.getenv("XDG_CACHE_HOME"), "[cache]")
                addPath(System.getenv("XDG_STATE_HOME"), "[logs]")
                addPath(System.getenv("XDG_RUNTIME_DIR"), "[runtime]")
                val homeDir = System.getProperty("user.home") ?: ""
                addPath("$homeDir/.config", "[appdata]")
                addPath("$homeDir/.local/share", "[data]")
                addPath("$homeDir/.cache", "[cache]")
                addPath("$homeDir/.local/state", "[logs]")
                addPath("$homeDir/.mozilla", "[browser]")
                addPath("$homeDir/.var/app", "[flatpak]")
                addPath("/tmp", "[temp]")
            }
        }

        for ((value, token) in minecraftValues()) addPath(value, token)
        for (address in localAddresses()) add(address, "[ip]")
        for (mac in localMacs()) add(mac, "[mac]")

        val sorted = values.entries
            .sortedByDescending { it.key.length }
            .map { it.key to it.value }

        cached = sorted
        return sorted
    }

    private fun minecraftValues(): List<Pair<String, String>> {
        val result = ArrayList<Pair<String, String>>()
        val client = minecraftClient() ?: return result

        val gameDir = invoke(client, setOf("getRunDirectory", "getGameDirectory"))
        when (gameDir) {
            is File -> result.add(gameDir.absolutePath to "[game]")
            is String -> result.add(gameDir to "[game]")
        }

        val session = invoke(client, setOf("getSession", "getUser", "getGameProfile"))
        if (session != null) {
            for ((names, token) in listOf(
                setOf("getUsername", "getName") to "[player]",
                setOf("getUuid", "getUUID", "getProfileId", "getId") to "[uuid]",
                setOf("getAccessToken", "getToken") to "[token]",
                setOf("getXuid", "getXUID") to "[xuid]",
                setOf("getClientId", "getClientID") to "[clientid]"
            )) {
                val value = invoke(session, names)?.toString()
                if (!value.isNullOrEmpty()) result.add(value to token)
            }
        }

        val serverEntry = invoke(client, setOf("getCurrentServerEntry", "getCurrentServer", "getServerEntry"))
        if (serverEntry != null) {
            for (name in listOf("getAddress", "getIp", "getIP", "getName", "getServerName", "address", "ip", "name")) {
                val value = read(serverEntry, setOf(name))
                if (!value.isNullOrEmpty()) result.add(value to "[server]")
            }
        }

        val world = invoke(client, setOf("getWorld", "level", "world"))
        if (world != null) {
            val key = invoke(world, setOf("getRegistryKey"))
            val id = if (key != null) invoke(key, setOf("getValue")) else null
            val text = id?.toString()
            if (!text.isNullOrEmpty()) result.add(text to "[world]")
        }

        val player = invoke(client, setOf("getPlayer", "player"))
        if (player != null) {
            val profile = invoke(player, setOf("getGameProfile", "getProfile"))
            val name = (if (profile != null) invoke(profile, setOf("getName")) else invoke(player, setOf("getGameProfileName")))?.toString()
            if (!name.isNullOrEmpty()) result.add(name to "[player]")
        }

        return result
    }

    private fun minecraftClient(): Any? = try {
        net.minecraft.client.MinecraftClient.getInstance()
    } catch (_: Throwable) {
        null
    }

    private fun read(target: Any, names: Set<String>): String? {
        val value = invoke(target, names) ?: return null
        return value.toString()
    }

    private fun invoke(target: Any, names: Set<String>): Any? {
        var type: Class<*>? = target.javaClass
        while (type != null) {
            for (method in type.declaredMethods) {
                if (method.parameterCount == 0 && names.contains(method.name)) {
                    try {
                        method.isAccessible = true
                        return method.invoke(target)
                    } catch (_: Throwable) {
                    }
                }
            }
            for (field in type.declaredFields) {
                if (names.contains(field.name)) {
                    try {
                        field.isAccessible = true
                        return field.get(target)
                    } catch (_: Throwable) {
                    }
                }
            }
            type = type.superclass
        }
        return null
    }

    private fun localAddresses(): List<String> {
        val result = ArrayList<String>()
        try {
            for (iface in NetworkInterface.getNetworkInterfaces()) {
                if (!iface.isUp) continue
                for (address in iface.inetAddresses) {
                    val host = address.hostAddress ?: continue
                    result.add(host)
                    val zone = host.indexOf('%')
                    if (zone > 0) result.add(host.substring(0, zone))
                }
            }
        } catch (_: Throwable) {
        }
        return result
    }

    private fun localMacs(): List<String> {
        val result = ArrayList<String>()
        try {
            for (iface in NetworkInterface.getNetworkInterfaces()) {
                val mac = iface.hardwareAddress ?: continue
                val colon = mac.joinToString(":") { String.format("%02x", it) }
                val dash = mac.joinToString("-") { String.format("%02x", it) }
                result.add(colon)
                result.add(dash)
                result.add(colon.uppercase())
                result.add(dash.uppercase())
            }
        } catch (_: Throwable) {
        }
        return result
    }
}