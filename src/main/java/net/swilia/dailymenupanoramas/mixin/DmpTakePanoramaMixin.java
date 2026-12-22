package net.swilia.dailymenupanoramas.mixin;

import net.minecraft.client.MinecraftClient;
import net.swilia.dailymenupanoramas.client.PanoramaConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(MinecraftClient.class)
public class DmpTakePanoramaMixin {
    @ModifyConstant(
        method = "takePanorama",
        constant = @Constant(intValue = 4096),
        require = 0
    )
    private int dmp$panoramaResolution(int original) {
        int res = PanoramaConfig.INSTANCE.getPanoramaResolution();
        return Math.max(256, Math.min(4096, res));
    }

    //? if >=26.1 {
    @ModifyArg(
        method = "grabPanoramixScreenshot",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/Screenshot;grab(Ljava/io/File;Ljava/lang/String;Lcom/mojang/blaze3d/pipeline/RenderTarget;ILjava/util/function/Consumer;)V"
        ),
        index = 3,
        require = 0
    )
    private int dmp$panoramaDownscale(int downscale) {
        return 1;
    }
    //?}
}