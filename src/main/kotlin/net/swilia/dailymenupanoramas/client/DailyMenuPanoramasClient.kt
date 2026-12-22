package net.swilia.dailymenupanoramas.client

import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.resource.ResourceManagerHelper
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener
import net.minecraft.resource.ResourceManager
import net.minecraft.resource.ResourceType
import net.minecraft.util.Identifier
import org.apache.logging.log4j.LogManager

class DailyMenuPanoramasClient : ClientModInitializer {

    private var primed = false

    override fun onInitializeClient() {
        PanoramaConfig.load()
        Telemetry.initIfEnabled()
        PanoramaCapture.init()
        ClientTickEvents.END_CLIENT_TICK.register { client ->
            if (!primed) {
                primed = true
                PolyPlusLobbyBridge.prime()
            }
            //? if <26.1 {
            if (!PanoramaConfig.crashReportingPromptShown &&
                client.currentScreen is net.minecraft.client.gui.screen.TitleScreen &&
                java.util.concurrent.ThreadLocalRandom.current().nextInt(100) < 25
            ) {
                client.setScreen(TelemetryConsentScreen(client.currentScreen))
            }
            //?}
            PanoramaCapture.tick(client)
        }
        ResourceManagerHelper.get(ResourceType.CLIENT_RESOURCES).registerReloadListener(
            object : SimpleSynchronousResourceReloadListener {
                override fun getFabricId(): Identifier = Identifier.of("daily_menu_panoramas", "pack_panoramas")

                //? if <26.1 {
                override fun reload(manager: ResourceManager) {
                    PanoramaLogic.invalidatePackPanoramaCache()
                    PanoramaLogic.preloadPackFaceTextures()
                    PanoramaLogic.ensureCurrentPackRegistered()
                    PolyPlusLobbyBridge.prime()
                }
                //?} else {
                /*override fun onResourceManagerReload(manager: ResourceManager) {
                    PanoramaLogic.invalidatePackPanoramaCache()
                    PanoramaLogic.preloadPackFaceTextures()
                    PanoramaLogic.ensureCurrentPackRegistered()
                    PolyPlusLobbyBridge.prime()
                }
                *///?}
            }
        )
    }
}