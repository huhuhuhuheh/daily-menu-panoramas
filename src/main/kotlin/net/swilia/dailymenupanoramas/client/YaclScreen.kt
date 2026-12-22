package net.swilia.dailymenupanoramas.client

import dev.isxander.yacl3.api.ButtonOption
import dev.isxander.yacl3.api.ConfigCategory
import dev.isxander.yacl3.api.Option
import dev.isxander.yacl3.api.OptionDescription
import dev.isxander.yacl3.api.OptionFlag
import dev.isxander.yacl3.api.OptionGroup
import dev.isxander.yacl3.api.YetAnotherConfigLib
import dev.isxander.yacl3.api.controller.BooleanControllerBuilder
import dev.isxander.yacl3.api.controller.CyclingListControllerBuilder
import net.minecraft.client.gui.screen.Screen
import net.minecraft.text.ClickEvent
import net.minecraft.text.Text
import net.minecraft.util.Formatting

private const val PREFIX = "text.daily_menu_panoramas.config"

private fun key(suffix: String) = Text.translatable("$PREFIX.$suffix")
private fun desc(suffix: String) = OptionDescription.of(key("$suffix.desc"))

private fun randomOption(): Option<Boolean> =
    Option.createBuilder<Boolean>()
        .name(key("random"))
        .description(desc("random"))
        .binding(
            false,
            { PanoramaConfig.shouldBeRandomInsteadOfOneAtAday },
            { PanoramaConfig.shouldBeRandomInsteadOfOneAtAday = it }
        )
        .controller { BooleanControllerBuilder.create(it).coloured(true).yesNoFormatter() }
        .build()

private fun periodOption(): Option<String> =
    Option.createBuilder<String>()
        .name(key("periodic"))
        .description(desc("periodic"))
        .binding(
            "daily",
            { PanoramaConfig.periodic },
            { PanoramaConfig.periodic = it }
        )
        .controller {
            CyclingListControllerBuilder.create<String>(it)
                .values(PanoramaConfig.VALID_PERIODS)
                .valueFormatter { value ->
                    val flag = when (value) {
                        "daily" -> key("periodic.daily")
                        "weekly" -> key("periodic.weekly")
                        else -> key("periodic.monthly")
                    }
                    key("periodic.value").copy().append(Text.literal(" ")).append(flag)
                }
        }
        .build()

private fun resourcePackOption(): Option<String> =
    Option.createBuilder<String>()
        .name(key("resourcepack"))
        .description(desc("resourcepack"))
        .binding(
            "disabled",
            { PanoramaConfig.resourcePackMode },
            { PanoramaConfig.resourcePackMode = it }
        )
        .controller {
            CyclingListControllerBuilder.create<String>(it)
                .values(PanoramaConfig.VALID_RESOURCE_PACK_MODES)
                .valueFormatter { value ->
                    when (value) {
                        "random" -> key("resourcepack.random")
                        "always" -> key("resourcepack.always")
                        "always_active" -> key("resourcepack.always_active")
                        "only_active" -> key("resourcepack.only_active")
                        else -> key("resourcepack.disabled")
                    }
                }
        }
        .build()

private fun captureVisibilityOption(): Option<String> =
    Option.createBuilder<String>()
        .name(key("capture_visibility"))
        .description(desc("capture_visibility"))
        .binding(
            "none",
            { PanoramaConfig.captureVisibility },
            { PanoramaConfig.captureVisibility = it }
        )
        .controller {
            CyclingListControllerBuilder.create<String>(it)
                .values(PanoramaConfig.VALID_CAPTURE_VISIBILITIES)
                .valueFormatter { value ->
                    when (value) {
                        "players" -> key("capture_visibility.players")
                        "entities" -> key("capture_visibility.entities")
                        "both" -> key("capture_visibility.both")
                        else -> key("capture_visibility.none")
                    }
                }
        }
        .build()

private fun disableSeasonEventsOption(): Option<Boolean> =
    Option.createBuilder<Boolean>()
        .name(key("disable_seasons"))
        .description(desc("disable_seasons"))
        .binding(
            false,
            { PanoramaConfig.disableSeasonEvents },
            { PanoramaConfig.disableSeasonEvents = it }
        )
        .flag(OptionFlag.GAME_RESTART)
        .controller { BooleanControllerBuilder.create(it).coloured(true).yesNoFormatter() }
        .build()

private fun telemetryOption(): Option<Boolean> =
    Option.createBuilder<Boolean>()
        .name(key("telemetry.activate"))
        .description(OptionDescription.of(telemetryDescription()))
        .binding(
            false,
            { PanoramaConfig.crashReportingEnabled },
            { v ->
                PanoramaConfig.crashReportingEnabled = v
                PanoramaConfig.crashReportingPromptShown = true
                if (v) Telemetry.initIfEnabled() else Telemetry.invalidate()
            }
        )
        .controller { BooleanControllerBuilder.create(it).coloured(true).yesNoFormatter() }
        .build()

private fun telemetryDescription(): net.minecraft.text.Text {
    return OptionDescription.of(key("telemetry.activate.desc")).text()
}

fun buildYaclScreen(parent: Screen): Screen =
    YetAnotherConfigLib.createBuilder()
        .title(key("title"))
        .category(
            ConfigCategory.createBuilder()
                .name(key("category"))
                .group(
                    OptionGroup.createBuilder()
                        .name(key("group"))
                        .description(desc("group"))
                        .option(randomOption())
                        .option(periodOption())
                        .option(resourcePackOption())
                        .option(captureVisibilityOption())
                        .option(disableSeasonEventsOption())
                        .build()
                )
                .build()
        )
        .category(
            ConfigCategory.createBuilder()
                .name(key("telemetry.category"))
                .group(
                    OptionGroup.createBuilder()
                        .name(key("telemetry.activate"))
                        .description(OptionDescription.of(key("telemetry.activate.desc")))
                        .option(telemetryOption())
                        .option(
                            ButtonOption.createBuilder()
                                .name(key("telemetry.policy"))
                                .action { screen, _ -> YaclPolicyLink.openPolicy(screen) }
                                .build()
                        )
                        .build()
                )
                .build()
        )
        .save { PanoramaConfig.save(); PanoramaLogic.invalidateNumericCache() }
        .build()
        .generateScreen(parent)