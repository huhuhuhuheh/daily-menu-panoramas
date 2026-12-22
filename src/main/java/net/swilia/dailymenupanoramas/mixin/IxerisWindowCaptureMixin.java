package net.swilia.dailymenupanoramas.mixin;

//? if <26.1 {
import net.minecraft.client.util.Window;
//?} else {
/*import com.mojang.blaze3d.platform.Window;
*///?}
import net.swilia.dailymenupanoramas.client.IxerisCaptureState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Window.class)
public class IxerisWindowCaptureMixin {
    //? if <26.1 {
    @Inject(method = "getFramebufferWidth", at = @At("RETURN"), cancellable = true, require = 0)
    private void dmp$overrideFramebufferWidth(CallbackInfoReturnable<Integer> cir) {
        if (IxerisCaptureState.active && IxerisCaptureState.resolution > 0) {
            cir.setReturnValue(IxerisCaptureState.resolution);
        }
    }

    @Inject(method = "getFramebufferHeight", at = @At("RETURN"), cancellable = true, require = 0)
    private void dmp$overrideFramebufferHeight(CallbackInfoReturnable<Integer> cir) {
        if (IxerisCaptureState.active && IxerisCaptureState.resolution > 0) {
            cir.setReturnValue(IxerisCaptureState.resolution);
        }
    }
    //?}

    @Inject(method = "getWidth", at = @At("RETURN"), cancellable = true, require = 0)
    private void dmp$overrideWidth(CallbackInfoReturnable<Integer> cir) {
        if (IxerisCaptureState.active && IxerisCaptureState.resolution > 0) {
            cir.setReturnValue(IxerisCaptureState.resolution);
        }
    }

    @Inject(method = "getHeight", at = @At("RETURN"), cancellable = true, require = 0)
    private void dmp$overrideHeight(CallbackInfoReturnable<Integer> cir) {
        if (IxerisCaptureState.active && IxerisCaptureState.resolution > 0) {
            cir.setReturnValue(IxerisCaptureState.resolution);
        }
    }
}