package com.otectus.mcaguiplus.mixin;

import com.otectus.mcaguiplus.client.screen.EditorSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "com.aetherianartificer.townstead.client.gui.character.ControlColumn", remap = false)
abstract class ControlColumnMixin {
    @ModifyVariable(method = "<init>(IIII)V", at = @At("LOAD"), argsOnly = true, index = 4)
    private int mcaguiplus$fitHeight(int height, int x, int y) {
        return EditorSkin.availableHeight(y, height);
    }
}
