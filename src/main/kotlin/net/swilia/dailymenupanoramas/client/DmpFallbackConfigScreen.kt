package net.swilia.dailymenupanoramas.client

import net.minecraft.client.MinecraftClient
import net.minecraft.client.gui.screen.Screen
import net.minecraft.client.gui.widget.ButtonWidget
import net.minecraft.text.Text

//? if <26.1 {
import net.minecraft.client.gui.screen.option.GameOptionsScreen
import net.minecraft.client.gui.tooltip.Tooltip
import net.minecraft.client.gui.widget.ClickableWidget
import net.minecraft.client.gui.widget.CyclingButtonWidget
private typealias DmpText = Text
private typealias DmpWidget = ClickableWidget
//?} else {
/*import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.client.gui.components.CycleButton
import net.minecraft.client.gui.components.Tooltip
import net.minecraft.client.gui.screens.options.OptionsSubScreen
private typealias DmpText = net.minecraft.network.chat.Component
private typealias DmpWidget = AbstractWidget
*///?}

//? if <26.1 {
class DmpFallbackConfigScreen(parent: Screen) :
    GameOptionsScreen(
        parent,
        MinecraftClient.getInstance().options,
        Text.translatable("text.daily_menu_panoramas.config.title")
    ) {
//?} else {
/*class DmpFallbackConfigScreen(parent: Screen) :
    OptionsSubScreen(
        parent,
        MinecraftClient.getInstance().options,
        Text.translatable("text.daily_menu_panoramas.config.title")
    ) {
*///?}

    private val parentScreen: Screen = parent

    override fun addOptions() {
        addHeader(key("group"))
        addWidgets(buildPanoramaWidgets())
        addHeader(key("telemetry.category"))
        addWidgets(buildTelemetryWidgets())
    }

    private fun addHeader(label: DmpText) {
        //? if <1.21.11 {
        /* */
        //?} else {
        /*//? if <26.1 {
        this.body?.addHeader(label)
        //?} else {
        this.list?.addHeader(label)
        //?}
        *///?}
    }

    private fun addWidgets(widgets: List<DmpWidget>) {
        //? if <26.1 {
        this.body?.addAll(widgets)
        //?} else {
        /*for (widget in widgets) {
            //? if >=26.2 {
            this.list?.addBig(widget)
            //?} else {
            this.list?.addSmall(listOf(widget))
            //?}
        }
        *///?}
    }

    private fun buildPanoramaWidgets(): List<DmpWidget> = listOf(
        toggleWidget("random", PanoramaConfig.shouldBeRandomInsteadOfOneAtAday) {
            PanoramaConfig.shouldBeRandomInsteadOfOneAtAday = it
        },
        toggleWidget("disable_seasons", PanoramaConfig.disableSeasonEvents) {
            PanoramaConfig.disableSeasonEvents = it
        },
        cycleWidget(
            "periodic",
            PanoramaConfig.VALID_PERIODS,
            PanoramaConfig.periodic,
            { value ->
                when (value) {
                    "weekly" -> key("periodic.weekly")
                    "monthly" -> key("periodic.monthly")
                    else -> key("periodic.daily")
                }
            }
        ) {
            PanoramaConfig.periodic = it
        },
        cycleWidget(
            "capture_visibility",
            PanoramaConfig.VALID_CAPTURE_VISIBILITIES,
            PanoramaConfig.captureVisibility,
            { value ->
                when (value) {
                    "players" -> key("capture_visibility.players")
                    "entities" -> key("capture_visibility.entities")
                    "both" -> key("capture_visibility.both")
                    else -> key("capture_visibility.none")
                }
            }
        ) {
            PanoramaConfig.captureVisibility = it
        },
        cycleWidget(
            "resourcepack",
            PanoramaConfig.VALID_RESOURCE_PACK_MODES,
            PanoramaConfig.resourcePackMode,
            { value ->
                when (value) {
                    "random" -> key("resourcepack.random")
                    "always" -> key("resourcepack.always")
                    "always_active" -> key("resourcepack.always_active")
                    "only_active" -> key("resourcepack.only_active")
                    else -> key("resourcepack.disabled")
                }
            }
        ) {
            PanoramaConfig.resourcePackMode = it
        }
    )

    private fun buildTelemetryWidgets(): List<DmpWidget> = listOf(
        telemetryWidget(),
        actionWidget(key("telemetry.policy"), tooltip("telemetry.policy")) {
            YaclPolicyLink.openPolicy(this)
        }
    )

    private fun key(suffix: String): DmpText =
        Text.translatable("text.daily_menu_panoramas.config.$suffix")

    private fun desc(suffix: String): DmpText =
        Text.translatable("text.daily_menu_panoramas.config.$suffix.desc")

    private fun onOff(value: Boolean): DmpText =
        Text.translatable(if (value) "options.on" else "options.off")

    private fun tooltip(suffix: String): Tooltip {
        //? if <26.1 {
        return Tooltip.of(desc(suffix))
        //?} else {
        /*return Tooltip.create(desc(suffix))
        *///?}
    }

    private fun toggleWidget(
        suffix: String,
        value: Boolean,
        onChange: (Boolean) -> Unit
    ): DmpWidget {
        //? if <26.1 {
        return CyclingButtonWidget.onOffBuilder(value)
            .tooltip { _: Boolean -> tooltip(suffix) }
            .build(0, 0, 150, 20, key(suffix)) { _, newValue ->
                onChange(newValue)
                saveNow()
            }
        //?} else {
        /*return CycleButton.onOffBuilder(value)
            .withTooltip { _: Boolean -> tooltip(suffix) }
            .create(0, 0, 150, 20, key(suffix)) { _, newValue ->
                onChange(newValue)
                saveNow()
            }
        *///?}
    }

    private fun cycleWidget(
        suffix: String,
        values: List<String>,
        current: String,
        labelFor: (String) -> DmpText,
        onChange: (String) -> Unit
    ): DmpWidget {
        //? if <1.21.11 {
        return CyclingButtonWidget.builder<String> { value -> labelFor(value) }
            .values(values)
            .initially(current)
            .tooltip { _: String -> tooltip(suffix) }
            .build(0, 0, 150, 20, key(suffix)) { _, newValue ->
                onChange(newValue)
                saveNow()
            }
        //?} else {
        /*//? if <26.1 {
        return CyclingButtonWidget.builder<String>({ value -> labelFor(value) }, current)
            .values(values)
            .tooltip { _: String -> tooltip(suffix) }
            .build(0, 0, 150, 20, key(suffix)) { _, newValue ->
                onChange(newValue)
                saveNow()
            }
        //?} else {
        return CycleButton.builder<String>({ value -> labelFor(value) }, current)
            .withValues(values)
            .withTooltip { _: String -> tooltip(suffix) }
            .create(0, 0, 150, 20, key(suffix)) { _, newValue ->
                onChange(newValue)
                saveNow()
            }
        //?}
        *///?}
    }

    private fun telemetryWidget(): DmpWidget {
        val label = key("telemetry.activate").copy()
            .append(Text.literal(": "))
            .append(onOff(PanoramaConfig.crashReportingEnabled))
        return actionWidget(label, tooltip("telemetry.activate")) {
            if (PanoramaConfig.crashReportingEnabled) {
                PanoramaConfig.crashReportingEnabled = false
                PanoramaConfig.crashReportingPromptShown = true
                Telemetry.invalidate()
                saveNow()
                this.init()
            } else {
                ScreenCompat.setScreen(MinecraftClient.getInstance(), TelemetryConsentScreen(this))
            }
        }
    }

    private fun actionWidget(label: DmpText, tooltip: Tooltip?, action: () -> Unit): DmpWidget {
        //? if <26.1 {
        val button = ButtonWidget.builder(label) { action() }
            .dimensions(0, 0, 150, 20)
            .build()
        //?} else {
        /*val button = ButtonWidget.builder(label) { action() }
            .bounds(0, 0, 150, 20)
            .build()
        *///?}
        if (tooltip != null) {
            button.setTooltip(tooltip)
        }
        return button
    }

    private fun saveNow() {
        PanoramaConfig.save()
        PanoramaLogic.invalidateNumericCache()
    }

    //? if <26.1 {
    override fun close() {
        saveNow()
        if (showRebootWarning()) return
        super.close()
    }
    //?} else {
    /*override fun onClose() {
        saveNow()
        super.onClose()
    }
    *///?}

    //? if <26.1 {
    private fun showRebootWarning(): Boolean {
        val enabled = buildList {
            if (PanoramaConfig.shouldBeRandomInsteadOfOneAtAday) add(key("random"))
            if (PanoramaConfig.disableSeasonEvents) add(key("disable_seasons"))
        }
        if (enabled.isEmpty()) return false
        val names = Text.empty()
        enabled.forEachIndexed { index, name ->
            if (index > 0) names.append(Text.translatable("text.daily_menu_panoramas.config.reboot.and"))
            names.append(name)
        }
        val title = Text.translatable("text.daily_menu_panoramas.config.reboot.title", names)
        val message = Text.translatable("text.daily_menu_panoramas.config.reboot.message")
        val client = MinecraftClient.getInstance()
        ScreenCompat.setScreen(
            client,
            DmpRebootWarningScreen(
                title,
                message,
                onCloseGame = { client.stop() },
                onLater = { ScreenCompat.setScreen(client, parentScreen) },
                onDisable = {
                    PanoramaConfig.shouldBeRandomInsteadOfOneAtAday = false
                    PanoramaConfig.disableSeasonEvents = false
                    saveNow()
                    ScreenCompat.setScreen(client, DmpFallbackConfigScreen(parentScreen))
                }
            )
        )
        return true
    }
    //?}
}