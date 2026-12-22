package net.swilia.dailymenupanoramas.mixin;

import org.spongepowered.asm.mixin.Mixin;

//? if <26.1 {
import dev.isxander.yacl3.gui.DescriptionWithName;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.swilia.dailymenupanoramas.client.YaclPolicyLink;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "dev.isxander.yacl3.gui.OptionDescriptionWidget")
public abstract class YaclDescriptionClickMixin {
    @Shadow
    private DescriptionWithName description;

    @Inject(method = "onMouseClicked(DD)Z", at = @At("HEAD"), cancellable = true)
    private void dmp$openPolicy(double mouseX, double mouseY, CallbackInfoReturnable<Boolean> cir) {
        if (this.description == null) return;
        ClickableWidget self = (ClickableWidget) (Object) this;
        if (!self.isMouseOver(mouseX, mouseY)) return;
        if (!YaclPolicyLink.isPolicyText(this.description.description().text().getString())) return;
        YaclPolicyLink.openPolicy();
        cir.setReturnValue(true);
    }
}
//?} else {
/*@Mixin(targets = "dev.isxander.yacl3.gui.OptionDescriptionWidget")
public abstract class YaclDescriptionClickMixin {
}
*///?}