package net.swilia.dailymenupanoramas.client

//? if <26.1 {
import net.minecraft.client.gui.DrawContext
import net.minecraft.client.gui.screen.Screen
import net.minecraft.client.gui.widget.ButtonWidget
import net.minecraft.client.gui.widget.CheckboxWidget
import net.minecraft.text.Text
import net.minecraft.util.Formatting
import net.minecraft.util.Identifier

class TelemetryConsentScreen(private val parent: Screen?) : Screen(Text.translatable("text.daily_menu_panoramas.telemetry.title")) {

    private var page = 0
    private var agreed = false

    override fun init() {
        this.clearChildren()

        val midX = this.width / 2
        val bottomY = this.height - 40

        if (page == 0) {
            this.addDrawableChild(
                ButtonWidget.builder(Text.translatable("text.daily_menu_panoramas.telemetry.next")) {
                    page = 1
                    this.init()
                }.dimensions(midX - 50, bottomY - 20, 100, 20).build()
            )
        } else {
            val checkbox = CheckboxWidget.builder(
                Text.translatable("text.daily_menu_panoramas.telemetry.agree"),
                textRenderer
            )
                .pos(0, bottomY - 50)
                .maxWidth(310)
                .checked(agreed)
                .callback { _, checked ->
                    agreed = checked
                    this.init()
                }
                .build()
            checkbox.setX(midX - checkbox.width / 2)
            this.addDrawableChild(checkbox)

            val enable = ButtonWidget.builder(Text.translatable("text.daily_menu_panoramas.telemetry.enable")) {
                agreeAndEnable()
            }.dimensions(midX + 5, bottomY - 20, 100, 20).build()
            enable.active = agreed
            this.addDrawableChild(enable)

            this.addDrawableChild(
                ButtonWidget.builder(Text.translatable("text.daily_menu_panoramas.telemetry.decline")) {
                    decline()
                }.dimensions(midX - 105, bottomY - 20, 100, 20).build()
            )
        }
    }

    override fun render(context: DrawContext, mouseX: Int, mouseY: Int, delta: Float) {
        this.renderPanoramaBackground(context, delta)
        super.render(context, mouseX, mouseY, delta)

        val midX = this.width / 2
        context.drawCenteredTextWithShadow(
            textRenderer,
            this.title.copy().formatted(Formatting.GOLD, Formatting.BOLD),
            midX,
            15,
            0xFFFFFFFF.toInt()
        )

        if (page == 0) {
            var y = 50
            y = drawWrapped(context, midX, y, 300, Text.translatable("text.daily_menu_panoramas.telemetry.intro"))
            y += 10
            y = drawWrapped(context, midX, y, 300, Text.translatable("text.daily_menu_panoramas.telemetry.question"))
            y += 10
            drawWrapped(
                context, midX, y, 300,
                Text.translatable("text.daily_menu_panoramas.telemetry.next_note").copy().formatted(Formatting.YELLOW)
            )
        } else {
            var y = 30
            for (raw in loadMarkdown().lines()) {
                val line = raw.trim()
                if (line.isEmpty()) {
                    y += 4
                    continue
                }
                y = drawWrapped(context, midX, y, 320, policyLine(line), 11)
                y += 2
            }
        }
    }

    private fun drawWrapped(context: DrawContext, midX: Int, startY: Int, width: Int, text: Text, lineHeight: Int = 12): Int {
        var y = startY
        for (line in textRenderer.wrapLines(text, width)) {
            context.drawCenteredTextWithShadow(textRenderer, line, midX, y, 0xFFFFFFFF.toInt())
            y += lineHeight
        }
        return y
    }

    private fun loadMarkdown(): String {
        return try {
            val name = Telemetry.telemetryMarkdownName(client?.options?.language)
            val manager = client?.resourceManager
            val resource = manager?.getResource(Identifier.of("daily_menu_panoramas", name))?.orElse(null)
                ?: manager?.getResource(Identifier.of("daily_menu_panoramas", "telemetry.md"))?.orElse(null)
            resource?.inputStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
        } catch (_: Exception) {
            ""
        }
    }

    private fun agreeAndEnable() {
        PanoramaConfig.crashReportingEnabled = true
        PanoramaConfig.crashReportingPromptShown = true
        PanoramaConfig.save()
        Telemetry.initIfEnabled()
        close()
    }

    private fun decline() {
        PanoramaConfig.crashReportingEnabled = false
        PanoramaConfig.crashReportingPromptShown = true
        PanoramaConfig.save()
        close()
    }

    override fun close() {
        if (!PanoramaConfig.crashReportingPromptShown) {
            PanoramaConfig.crashReportingPromptShown = true
            PanoramaConfig.save()
        }
        client?.setScreen(parent)
    }
}
//?} else {
/*import net.minecraft.client.MinecraftClient
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screen.Screen
import net.minecraft.client.gui.components.Checkbox
import net.minecraft.client.gui.widget.ButtonWidget
import net.minecraft.text.Text
import net.minecraft.util.Formatting
import net.minecraft.util.Identifier

class TelemetryConsentScreen(private val parent: Screen?) :
    Screen(Text.translatable("text.daily_menu_panoramas.telemetry.title")) {

    private var page = 0
    private var agreed = false

    override fun init() {
        this.clearChildren()
        val midX = this.width / 2
        val bottomY = this.height - 40

        if (page == 0) {
            this.addDrawableChild(
                ButtonWidget.builder(Text.translatable("text.daily_menu_panoramas.telemetry.next")) {
                    page = 1
                    this.init()
                }.bounds(midX - 50, bottomY - 20, 100, 20).build()
            )
        } else {
            val checkbox = Checkbox.builder(
                Text.translatable("text.daily_menu_panoramas.telemetry.agree"),
                this.font
            )
                .pos(0, bottomY - 50)
                .maxWidth(310)
                .selected(agreed)
                .onValueChange { _, checked ->
                    agreed = checked
                    this.init()
                }
                .build()
            checkbox.setX(midX - checkbox.width / 2)
            this.addDrawableChild(checkbox)

            val enable = ButtonWidget.builder(Text.translatable("text.daily_menu_panoramas.telemetry.enable")) {
                agreeAndEnable()
            }.bounds(midX + 5, bottomY - 20, 100, 20).build()
            enable.active = agreed
            this.addDrawableChild(enable)

            this.addDrawableChild(
                ButtonWidget.builder(Text.translatable("text.daily_menu_panoramas.telemetry.decline")) {
                    decline()
                }.bounds(midX - 105, bottomY - 20, 100, 20).build()
            )
        }
    }

    //? if >=26.4 {
    override fun extractRenderState(g: GuiGraphicsExtractor) {
        super.extractRenderState(g)
        drawConsent(g)
    }
    //?} else {
    override fun extractRenderState(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, delta: Float) {
        super.extractRenderState(g, mouseX, mouseY, delta)
        drawConsent(g)
    }
    //?}

    private fun drawConsent(g: GuiGraphicsExtractor) {
        val midX = this.width / 2
        g.centeredText(
            this.font,
            this.title.copy().withStyle(Formatting.GOLD, Formatting.BOLD),
            midX,
            15,
            -1
        )

        if (page == 0) {
            var y = 50
            y = drawWrapped(g, midX, y, 300, Text.translatable("text.daily_menu_panoramas.telemetry.intro"))
            y += 10
            y = drawWrapped(g, midX, y, 300, Text.translatable("text.daily_menu_panoramas.telemetry.question"))
            y += 10
            drawWrapped(
                g, midX, y, 300,
                Text.translatable("text.daily_menu_panoramas.telemetry.next_note").copy().withStyle(Formatting.YELLOW)
            )
        } else {
            var y = 30
            for (raw in loadMarkdown().lines()) {
                val line = raw.trim()
                if (line.isEmpty()) {
                    y += 4
                    continue
                }
                y = drawWrapped(g, midX, y, 320, policyLine(line), 11)
                y += 2
            }
        }
    }

    private fun drawWrapped(
        g: GuiGraphicsExtractor,
        midX: Int,
        startY: Int,
        width: Int,
        text: net.minecraft.network.chat.Component,
        lineHeight: Int = 12
    ): Int {
        var y = startY
        for (line in this.font.split(text, width)) {
            g.centeredText(this.font, line, midX, y, -1)
            y += lineHeight
        }
        return y
    }

    private fun loadMarkdown(): String {
        return try {
            val name = Telemetry.telemetryMarkdownName(this.minecraft.options.languageCode)
            val manager = this.minecraft.resourceManager
            val resource = manager
                .getResource(Identifier.of("daily_menu_panoramas", name))
                .orElse(null)
                ?: manager.getResource(Identifier.of("daily_menu_panoramas", "telemetry.md")).orElse(null)
            resource?.open()?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
        } catch (_: Exception) {
            ""
        }
    }

    private fun agreeAndEnable() {
        PanoramaConfig.crashReportingEnabled = true
        PanoramaConfig.crashReportingPromptShown = true
        PanoramaConfig.save()
        Telemetry.initIfEnabled()
        finish()
    }

    private fun decline() {
        PanoramaConfig.crashReportingEnabled = false
        PanoramaConfig.crashReportingPromptShown = true
        PanoramaConfig.save()
        finish()
    }

    private fun finish() {
        if (!PanoramaConfig.crashReportingPromptShown) {
            PanoramaConfig.crashReportingPromptShown = true
            PanoramaConfig.save()
        }
        ScreenCompat.setScreen(this.minecraft, this.parent)
    }

    override fun onClose() {
        finish()
    }
}
*///?}