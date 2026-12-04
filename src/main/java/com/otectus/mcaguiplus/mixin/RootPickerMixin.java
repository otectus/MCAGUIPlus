package com.otectus.mcaguiplus.mixin;

import com.otectus.mcaguiplus.client.screen.EditorSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "com.aetherianartificer.townstead.client.gui.root.RootPicker", remap = false)
abstract class RootPickerMixin {
    @ModifyVariable(method = "build", at = @At("HEAD"), argsOnly = true, ordinal = 3)
    private static int mcaguiplus$fitHeight(int height) {
        return EditorSkin.pageHeight(height);
    }
}
