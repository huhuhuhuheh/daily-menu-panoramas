package net.swilia.dailymenupanoramas.client

import net.minecraft.client.MinecraftClient
import net.minecraft.client.gui.screen.Screen

object ScreenCompat {
    fun setScreen(client: MinecraftClient, screen: Screen?) {
        //? if <26.1 {
        client.setScreen(screen)
        //?} else {
        /*if (screen != null) {
            client.setScreenAndShow(screen)
        }
        *///?}
    }
}