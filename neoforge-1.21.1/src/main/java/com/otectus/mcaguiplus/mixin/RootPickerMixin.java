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
@Mixin(targets = "com.aetherianartificer.townstead.client.gui.root.RootPicker", remap = false)
abstract class RootPickerMixin {
    @ModifyVariable(
            method = "build(Lnet/minecraft/client/Minecraft;Lnet/minecraft/client/gui/screens/Screen;Lnet/minecraft/world/entity/LivingEntity;IIIILcom/aetherianartificer/townstead/client/gui/root/RootEditSession;)Lcom/aetherianartificer/townstead/client/gui/root/RootPicker$Widgets;",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 3,
            require = 0
    )
    private static int mcaguiplus$fitHeight(int height) {
        return EditorSkin.pageHeight(height);
    }
}
