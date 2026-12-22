package net.swilia.dailymenupanoramas.mixin;

import net.swilia.dailymenupanoramas.IrisBypass;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.IrisRenderingPipeline")
public class IrisShadowCaptureMixin {
	@Inject(method = "renderShadows", at = @At("HEAD"), cancellable = true, require = 0)
	private void dmp$skipShadowsDuringCapture(CallbackInfo ci) {
		if (IrisBypass.captureActive) {
			ci.cancel();
		}
	}
}