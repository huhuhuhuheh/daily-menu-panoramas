stonecutter active "1.21.5" /* [SC] DO NOT EDIT */

stonecutter parameters {
    replacements {
        string(current.parsed >= "26.1") {
            replace("takePanorama", "grabPanoramixScreenshot")
            replace("ClientCommandManager", "ClientCommands")
            replace("net.minecraft.client.gui.screen.", "net.minecraft.client.gui.screens.")
            replace("net.minecraft.client.texture.TextureManager", "net.minecraft.client.renderer.texture.TextureManager")
            replace("net.minecraft.client.texture.NativeImageBackedTexture", "net.minecraft.client.renderer.texture.NativeImageBackedTexture")
            replace("net.minecraft.client.texture.TextureContents", "net.minecraft.client.renderer.texture.TextureContents")
            replace("net.minecraft.client.texture.MipmapStrategy", "net.minecraft.client.renderer.texture.MipmapStrategy")
            replace("net.minecraft.client.resource.metadata.TextureResourceMetadata", "net.minecraft.client.resources.metadata.texture.TextureMetadataSection")
            replace("TextureResourceMetadata", "TextureMetadataSection")
            replace("net.minecraft.client.texture.CubemapTexture", "net.minecraft.client.renderer.texture.CubeMapTexture")
            replace("extends CubemapTexture", "extends CubeMapTexture")
            replace("net.minecraft.client.texture.NativeImage", "com.mojang.blaze3d.platform.NativeImage")
            replace("net.minecraft.client.gui.CubeMapRenderer", "net.minecraft.client.renderer.CubeMap")
            replace("net.minecraft.client.MinecraftClient", "net.minecraft.client.Minecraft")
            replace("net.minecraft.client.gui.DrawContext", "net.minecraft.client.gui.GuiGraphics")
            replace("net.minecraft.client.gui.widget.", "net.minecraft.client.gui.components.")
            replace("net.minecraft.text.Text", "net.minecraft.network.chat.Component")
            replace("net.minecraft.util.Identifier", "net.minecraft.resources.Identifier")
            replace("MinecraftClient", "Minecraft")
            replace("ResourceType", "PackType")
            replace("net.minecraft.util.Formatting", "net.minecraft.ChatFormatting")
            replace("net.minecraft.util.Util", "net.minecraft.Util")
            replace("net.minecraft.text.", "net.minecraft.network.chat.")
            replace("net.minecraft.resource.ResourceManager", "net.minecraft.server.packs.resources.ResourceManager")
            replace("net.minecraft.resource.ResourceType", "net.minecraft.server.packs.PackType")
            replace("net/minecraft/client/texture/TextureContents", "net/minecraft/client/renderer/texture/TextureContents")
            replace("net/minecraft/resource/ResourceManager", "net/minecraft/server/packs/resources/ResourceManager")
            replace("net/minecraft/util/Identifier", "net/minecraft/resources/Identifier")
            replace("@Mixin(CubeMapRenderer.class)", "@Mixin(CubeMap.class)")
            replace("@Mixin(CubemapTexture.class)", "@Mixin(CubeMapTexture.class)")
            replace("new CubemapTexture(base)", "new CubeMapTexture(base)")
            replace("Identifier.of(", "Identifier.fromNamespaceAndPath(")
            replace("client?.setScreen(", "minecraft?.setScreenAndShow(")
            replace("registerTexture(", "register(")
            replace("setScreen(", "setScreenAndShow(")
            replace("drawCenteredTextWithShadow", "drawCenteredString")
            replace("renderPanoramaBackground", "renderPanorama")
            replace("addDrawableChild", "addRenderableWidget")
            replace("clearChildren", "clearWidgets")
            replace("net.minecraft.client.gui.widget.ButtonWidget", "net.minecraft.client.gui.components.Button")
            replace("ButtonWidget.builder", "Button.builder")
            replace("textRenderer", "font")
            replace("Formatting.", "ChatFormatting.")
            replace("Text.", "Component.")
        }
        string(current.parsed >= "26.1" && current.parsed < "26.4") {
            replace("net.minecraft.client.texture.AbstractTexture", "net.minecraft.client.renderer.texture.AbstractTexture")
        }
        string(current.parsed >= "26.4") {
            replace("net.minecraft.client.texture.AbstractTexture", "net.minecraft.client.renderer.texture.TextureHandle")
            replace("AbstractTexture", "TextureHandle")
        }
    }
}