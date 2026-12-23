package com.otectus.mcaguiplus.mixin;

import com.otectus.mcaguiplus.client.screen.EditorSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Lets this Townstead page use the panel height MCA GUI+ gives it. Gated by {@link TownsteadMixinPlugin} and marked
 * {@code require = 0} so a Townstead update that reshapes this signature degrades gracefully.
 */
@Pseudo
@Mixin(targets = "com.aetherianartificer.townstead.client.gui.aspect.AspectPage", remap = false)
abstract class AspectPageMixin {
    @ModifyVariable(
            method = "build(IIIIIILjava/util/function/Consumer;Ljava/lang/Runnable;)V",
            at = @At("HEAD"),
            argsOnly = true,
            index = 5,
            require = 0
    )
    private static int mcaguiplus$fitHeight(int height) {
        return EditorSkin.pageHeight(height);
    }
}
