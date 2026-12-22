package net.swilia.dailymenupanoramas.client

//? if <26.1 {
import net.minecraft.client.gui.DrawContext
import net.minecraft.client.gui.screen.Screen
import net.minecraft.client.gui.widget.ButtonWidget
import net.minecraft.text.Text
import net.minecraft.util.Formatting
import net.minecraft.util.Identifier

class TelemetryPolicyScreen(private val parent: Screen?) : Screen(Text.translatable("text.daily_menu_panoramas.config.telemetry.policy")) {

    override fun init() {
        this.clearChildren()
        val midX = this.width / 2
        val bottomY = this.height - 30
        this.addDrawableChild(
            ButtonWidget.builder(Text.translatable("text.daily_menu_panoramas.config.telemetry.back")) {
                close()
            }.dimensions(midX - 50, bottomY - 20, 100, 20).build()
        )
    }

    override fun render(context: DrawContext, mouseX: Int, mouseY: Int, delta: Float) {
        this.renderPanoramaBackground(context, delta)
        super.render(context, mouseX, mouseY, delta)
        val midX = this.width / 2
        context.drawCenteredTextWithShadow(
            textRenderer,
            Text.translatable("text.daily_menu_panoramas.telemetry.title").copy().formatted(Formatting.GOLD, Formatting.BOLD),
            midX,
            12,
            0xFFFFFFFF.toInt()
        )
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

    override fun close() {
        client?.setScreen(parent)
    }
}
//?} else {
/*import net.minecraft.client.MinecraftClient
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screen.Screen
import net.minecraft.client.gui.widget.ButtonWidget
import net.minecraft.text.Text
import net.minecraft.util.Formatting
import net.minecraft.util.Identifier

class TelemetryPolicyScreen(private val parent: Screen?) : Screen(Text.translatable("text.daily_menu_panoramas.config.telemetry.policy")) {
    override fun init() {
        this.clearChildren()
        val midX = this.width / 2
        this.addDrawableChild(
            ButtonWidget.builder(Text.translatable("text.daily_menu_panoramas.config.telemetry.back")) {
                this.onClose()
            }.bounds(midX - 50, this.height - 30, 100, 20).build()
        )
    }

    //? if >=26.4 {
    /*override fun extractBackground(g: GuiGraphicsExtractor) {
        super.extractBackground(g)
        drawPolicyBackground(g)
    }

    override fun extractRenderState(g: GuiGraphicsExtractor) {
        super.extractRenderState(g)
        drawPolicyText(g)
    }
    *///?} else {
    override fun extractBackground(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
        super.extractBackground(g, mouseX, mouseY, partialTick)
        drawPolicyBackground(g)
    }

    override fun extractRenderState(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
        super.extractRenderState(g, mouseX, mouseY, partialTick)
        drawPolicyText(g)
    }
    //?}

    private fun drawPolicyBackground(g: GuiGraphicsExtractor) {
        g.fill(0, 0, this.width, this.height, 0xC0101010.toInt())
    }

    private fun drawPolicyText(g: GuiGraphicsExtractor) {
        val midX = this.width / 2
        g.centeredText(
            this.font,
            Text.translatable("text.daily_menu_panoramas.telemetry.title").copy().withStyle(Formatting.GOLD, Formatting.BOLD),
            midX,
            12,
            -1
        )
        val left = 20
        val wrap = (this.width - left * 2).coerceAtLeast(120)
        var y = 30
        g.enableScissor(0, 28, this.width, this.height - 46)
        for (raw in loadMarkdown().lines()) {
            val line = raw.trim()
            if (line.isEmpty()) {
                y += 4
                if (y > this.height - 48) break
                continue
            }
            y = drawWrapped(g, left, y, wrap, policyLine(line), 11)
            y += 2
            if (y > this.height - 48) break
        }
        g.disableScissor()
    }

    private fun drawWrapped(g: GuiGraphicsExtractor, x: Int, startY: Int, width: Int, text: Component, lineHeight: Int = 11): Int {
        var y = startY
        for (line in this.font.split(text, width)) {
            g.text(this.font, line, x, y, -1)
            y += lineHeight
        }
        return y
    }

    private fun loadMarkdown(): String {
        return try {
            val name = Telemetry.telemetryMarkdownName(this.minecraft.options.languageCode)
            val manager = this.minecraft.resourceManager
            val resource = manager.getResource(Identifier.of("daily_menu_panoramas", name)).orElse(null)
                ?: manager.getResource(Identifier.of("daily_menu_panoramas", "telemetry.md")).orElse(null)
            resource?.open()?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
        } catch (_: Exception) {
            ""
        }
    }

    override fun onClose() {
        ScreenCompat.setScreen(this.minecraft, this.parent)
    }
}
*///?}