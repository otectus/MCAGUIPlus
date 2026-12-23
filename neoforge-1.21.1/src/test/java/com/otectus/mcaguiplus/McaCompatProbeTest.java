package com.otectus.mcaguiplus;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.otectus.mcaguiplus.client.compat.McaEditorAccess;
import com.otectus.mcaguiplus.mixin.TownsteadMixinPlugin;
import net.conczin.mca.client.gui.PreviewEntityAnimation;
import net.conczin.mca.client.model.VillagerPlayerModel;
import net.conczin.mca.client.resources.ClientAppearanceCatalog;
import net.conczin.mca.client.resources.ColorPalette;
import net.conczin.mca.client.resources.EyeTextureLayers;
import net.conczin.mca.client.resources.VillagerAppearance;
import net.conczin.mca.entity.VillagerLike;
import net.conczin.mca.entity.ai.EyeGenetics;
import net.conczin.mca.entity.ai.relationship.Gender;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;
import org.apache.maven.artifact.versioning.VersionRange;
import org.junit.jupiter.api.Test;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Automated ABI probe tests against MCA 7.8.5+1.21.1, NeoForge 21.1 version ranges, and 1.21.1 Townstead mixins.
 */
class McaCompatProbeTest {

    @Test
    void mcaEditorAccessAndMca785ApisResolveCleanly() throws Exception {
        assertTrue(McaEditorAccess.canReplace(), "McaEditorAccess.canReplace() must be true against MCA 7.8.5+1.21.1");
        assertTrue(McaEditorAccess.all785TargetsResolved(), "Every MCA 7.8.5 reflection target must resolve");

        // Verify 7.8.5 API signatures directly against the target MCA JAR.
        assertEquals(int.class, ColorPalette.class.getMethod("getColor", float.class, float.class, float.class).getReturnType());
        assertEquals(int.class, VillagerAppearance.class.getMethod("skinColor", VillagerLike.class).getReturnType());
        assertEquals(int.class, VillagerAppearance.class.getMethod("staticHairColor", VillagerLike.class).getReturnType());
        assertNotNull(ClientAppearanceCatalog.class.getMethod("eyeIdsForEditor", Gender.class));
        assertNotNull(EyeTextureLayers.class.getMethod("getStaticEyeColor", VillagerLike.class, boolean.class));
        assertNotNull(VillagerLike.class.getMethod("isSlim"));
        assertNotNull(VillagerLike.class.getMethod("setSlim", boolean.class));
        assertNotNull(VillagerLike.class.getMethod("getEyeTexture"));
        assertNotNull(VillagerLike.class.getMethod("getEyeHeightOffset"));
        assertNotNull(EyeGenetics.class);
        assertNotNull(VillagerPlayerModel.class);
        assertNotNull(PreviewEntityAnimation.class.getDeclaredMethod("renderEntityInInventory",
                net.minecraft.client.gui.GuiGraphics.class, float.class, float.class, float.class,
                org.joml.Vector3f.class, org.joml.Quaternionf.class, org.joml.Quaternionf.class,
                net.minecraft.world.entity.LivingEntity.class));
    }

    @Test
    void versionRangesAcceptExpected78xAndNeoForge211Builds() throws Exception {
        VersionRange mcaRange = VersionRange.createFromVersionSpec(
                System.getProperty("mcaguiplus.mcaVersionRange", "[7.8.1,8)"));
        assertFalse(mcaRange.containsVersion(new DefaultArtifactVersion("7.7.36+1.21.1")));
        assertFalse(mcaRange.containsVersion(new DefaultArtifactVersion("7.8.0")));
        assertTrue(mcaRange.containsVersion(new DefaultArtifactVersion("7.8.1+1.21.1")));
        assertTrue(mcaRange.containsVersion(new DefaultArtifactVersion("7.8.4+1.21.1")));
        assertTrue(mcaRange.containsVersion(new DefaultArtifactVersion("7.8.5+1.21.1")));
        assertFalse(mcaRange.containsVersion(new DefaultArtifactVersion("8.0.0")));

        VersionRange neoRange = VersionRange.createFromVersionSpec(
                System.getProperty("mcaguiplus.neoforgeVersionRange", "[21.1,21.2)"));
        assertFalse(neoRange.containsVersion(new DefaultArtifactVersion("21.0.167")));
        assertTrue(neoRange.containsVersion(new DefaultArtifactVersion("21.1.250")));
        assertTrue(neoRange.containsVersion(new DefaultArtifactVersion("21.1.268")));
        assertFalse(neoRange.containsVersion(new DefaultArtifactVersion("21.2.0")));
    }

    @Test
    void townsteadMixinsAreOptionalPluginGatedWithExact1211Descriptors() throws Exception {
        try (InputStream in = McaCompatProbeTest.class.getResourceAsStream("/mcaguiplus.mixins.json")) {
            assertNotNull(in, "mcaguiplus.mixins.json missing");
            JsonObject cfg = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            assertFalse(cfg.get("required").getAsBoolean());
            assertEquals("JAVA_21", cfg.get("compatibilityLevel").getAsString());
            assertEquals("com.otectus.mcaguiplus.mixin.TownsteadMixinPlugin", cfg.get("plugin").getAsString());
            assertEquals(0, cfg.getAsJsonObject("injectors").get("defaultRequire").getAsInt());
        }

        TownsteadMixinPlugin plugin = new TownsteadMixinPlugin();
        plugin.onLoad("com.otectus.mcaguiplus.mixin");
        assertFalse(plugin.shouldApplyMixin("com.aetherianartificer.townstead.client.gui.aspect.AspectPage",
                "com.otectus.mcaguiplus.mixin.AspectPageMixin"));

        assertDescriptor("com.otectus.mcaguiplus.mixin.AspectPageMixin", "mcaguiplus$fitHeight",
                "build(IIIIIILjava/util/function/Consumer;Ljava/lang/Runnable;)V");
        assertDescriptor("com.otectus.mcaguiplus.mixin.RootPickerMixin", "mcaguiplus$fitHeight",
                "build(Lnet/minecraft/client/Minecraft;Lnet/minecraft/client/gui/screens/Screen;Lnet/minecraft/world/entity/LivingEntity;IIIILcom/aetherianartificer/townstead/client/gui/root/RootEditSession;)Lcom/aetherianartificer/townstead/client/gui/root/RootPicker$Widgets;");
        assertDescriptor("com.otectus.mcaguiplus.mixin.ControlColumnMixin", "mcaguiplus$fitHeight",
                "<init>(IIII)V");
    }

    private static void assertDescriptor(String mixinClass, String methodName, String expectedTarget) throws Exception {
        Class<?> cls = Class.forName(mixinClass);
        Method found = null;
        for (Method m : cls.getDeclaredMethods()) {
            if (m.getName().equals(methodName)) {
                found = m;
                break;
            }
        }
        assertNotNull(found, "Missing mixin method " + mixinClass + "#" + methodName);
        ModifyVariable mv = found.getAnnotation(ModifyVariable.class);
        assertNotNull(mv, "Missing @ModifyVariable on " + mixinClass + "#" + methodName);
        assertEquals(1, mv.method().length);
        assertEquals(expectedTarget, mv.method()[0]);
        assertEquals(0, mv.require());
    }
}
