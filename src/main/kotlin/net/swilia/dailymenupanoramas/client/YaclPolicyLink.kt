package net.swilia.dailymenupanoramas.client

import net.minecraft.client.MinecraftClient
import net.minecraft.client.gui.screen.Screen

object YaclPolicyLink {
    private const val POLICY_KEY = "text.daily_menu_panoramas.config.telemetry.policy"

    @JvmStatic
    fun isPolicyText(text: String): Boolean {
        //? if <26.1 {
        val label = net.minecraft.text.Text.translatable(POLICY_KEY).string
        return text.contains(label)
        //?} else {
        /*return false
        *///?}
    }

    @JvmStatic
    fun openPolicy() {
        //? if <26.1 {
        val client = MinecraftClient.getInstance()
        val current: Screen = client.currentScreen ?: return
        client.setScreen(TelemetryPolicyScreen(current))
        //?}
    }

    @JvmStatic
    fun openPolicy(parent: Screen) {
        ScreenCompat.setScreen(MinecraftClient.getInstance(), TelemetryPolicyScreen(parent))
    }
}