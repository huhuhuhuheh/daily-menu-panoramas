import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    kotlin("jvm") version "2.3.20"
    id("dev.kikugie.loom-back-compat")
    id("maven-publish")
}

version = "${sc.properties["mod.version"]}+${sc.current.version}"
base.archivesName = sc.properties["mod.id"] as String

val requiredJava: JavaVersion = when {
    sc.current.parsed >= "26.1" -> JavaVersion.VERSION_25
    else -> JavaVersion.VERSION_21
}

repositories {
    maven("https://maven.quiltmc.org/repository/release") { name = "Quilt" }
    exclusiveContent {
        forRepository { maven("https://maven.isxander.dev/releases") }
        filter { includeGroup("dev.isxander") }
    }
    exclusiveContent {
        forRepository { maven("https://api.modrinth.com/maven") { name = "Modrinth" } }
        filter { includeGroup("maven.modrinth") }
    }
}

dependencies {
    minecraft("com.mojang:minecraft:${sc.current.version}")
    if (sc.current.parsed >= "26.1") {
        loomx.applyMojangMappings()
    } else {
        mappings("net.fabricmc:yarn:${sc.properties["deps.yarn"]}:v2")
    }

    modImplementation("net.fabricmc:fabric-loader:${sc.properties["deps.fabric_loader"]}")
    modImplementation("net.fabricmc:fabric-language-kotlin:${sc.properties["deps.kotlin_loader"]}")
    modImplementation("net.fabricmc.fabric-api:fabric-api:${sc.properties["deps.fabric_api"]}")
    modImplementation("dev.isxander:yet-another-config-lib:${sc.properties["deps.yacl"]}")
    modImplementation("maven.modrinth:mOgUt4GM:${sc.properties["deps.modmenu"]}")

    include(implementation("io.sentry:sentry:8.16.0")!!)
}

java {
    withSourcesJar()
    toolchain {
        languageVersion = JavaLanguageVersion.of(requiredJava.majorVersion.toInt())
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(requiredJava.majorVersion.toInt())
}

tasks.withType<KotlinCompile>().configureEach {
    compilerOptions.jvmTarget.set(JvmTarget.fromTarget(requiredJava.majorVersion))
}

tasks.processResources {
    val javaVer = requiredJava.majorVersion.toString()
    val props = mapOf(
        "version" to project.version.toString(),
        "minecraft" to sc.properties["mod.mc_compat"] as String,
        "loader" to Regex("\\d+\\.\\d+").find(sc.properties["deps.fabric_loader"] as String)!!.value,
        "kotlin_loader_version" to sc.properties["deps.kotlin_loader"] as String,
        "modmenu_version" to sc.properties["deps.modmenu"] as String,
        "yacl_version" to sc.properties["deps.yacl"] as String,
        "java" to javaVer,
    )
    inputs.properties(props)
    filteringCharset = "UTF-8"
    filesMatching("fabric.mod.json") { expand(props) }
    filesMatching("*.mixins.json") { expand("java" to javaVer) }

    val dsnFromEnv = System.getenv("DMP_SENTRY_DSN") ?: System.getenv("SENTRY_DSN")
    val dsnFromFile = run {
        val f = rootProject.file(".env")
        if (!f.exists()) null else {
            f.readLines().asSequence()
                .map { it.trim() }
                .filter { it.isNotBlank() && !it.startsWith("#") && !it.startsWith(";") }
                .map { it.removePrefix("export ").trim() }
                .firstOrNull { it.startsWith("DMP_SENTRY_DSN=") || it.startsWith("SENTRY_DSN=") }
                ?.substringAfter("=", "")
                ?.trim()
                ?.trim('"')
                ?.trim('\'')
                ?.takeIf { it.isNotBlank() }
        }
    }
    val dsn = (dsnFromEnv ?: dsnFromFile ?: "").trim()
    inputs.property("dmpSentryDsn", dsn)
    doLast {
        val outDir = destinationDir.resolve("assets/daily_menu_panoramas")
        outDir.mkdirs()
        File(outDir, "sentry_dsn.txt").writeText(dsn, Charsets.UTF_8)
    }
}

tasks.register<Copy>("buildAndCollect") {
    group = "build"
    description = "Builds the mod jar and sources jar and copies them to build/libs/<mod version>/"
    from(
        loomx.modJar.flatMap { it.archiveFile },
        tasks.named<org.gradle.api.tasks.bundling.Jar>("sourcesJar").flatMap { it.archiveFile },
    )
    into(rootProject.layout.buildDirectory.dir("libs/${sc.properties["mod.version"]}"))
}

tasks.jar {
    from("LICENSE") {
        rename { "${it}_${project.base.archivesName.get()}" }
    }
}