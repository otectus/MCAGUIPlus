package com.otectus.mcaguiplus;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.otectus.mcaguiplus.client.compat.McaEditorAccess;
import com.otectus.mcaguiplus.mixin.TownsteadMixinPlugin;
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
 * Automated ABI probe tests for MCA 7.7.6+1.20.1 reflection targets (CG-011), mods.toml MCA version bounds,
 * and hardened Townstead optional mixins (CG-014).
 */
class McaCompatProbeTest {

    @Test
    void mcaEditorAccessResolvesAllTargetsAgainstMca776() {
        assertTrue(McaEditorAccess.canReplace(), "McaEditorAccess.canReplace() must be true against MCA 7.7.6+1.20.1");
        assertTrue(McaEditorAccess.allTargetsResolved(), "Every required and optional MCA reflection target must resolve");
    }

    @Test
    void mcaVersionRangeRejectsPreRelocation770AndMajor8WhileAccepting771Through776() throws Exception {
        String rawRange = System.getProperty("mcaguiplus.mcaVersionRange", "[7.7.1,8)");
        VersionRange range = VersionRange.createFromVersionSpec(rawRange);

        assertFalse(range.containsVersion(new DefaultArtifactVersion("7.6.26")), "7.6.26 must be rejected");
        assertFalse(range.containsVersion(new DefaultArtifactVersion("7.7.0-beta.1")), "7.7.0-beta.1 must be rejected");
        assertFalse(range.containsVersion(new DefaultArtifactVersion("7.7.0-beta.2")), "7.7.0-beta.2 must be rejected");
        assertFalse(range.containsVersion(new DefaultArtifactVersion("7.7.0")), "7.7.0 must be rejected");
        assertTrue(range.containsVersion(new DefaultArtifactVersion("7.7.1")), "7.7.1 must be accepted");
        assertTrue(range.containsVersion(new DefaultArtifactVersion("7.7.6+1.20.1")), "7.7.6+1.20.1 must be accepted");
        assertFalse(range.containsVersion(new DefaultArtifactVersion("8.0.0")), "8.0.0 must be rejected");
    }

    @Test
    void townsteadMixinsAreOptionalPluginGatedWithExactDescriptors() throws Exception {
        try (InputStream in = McaCompatProbeTest.class.getResourceAsStream("/mcaguiplus.mixins.json")) {
            assertNotNull(in, "mcaguiplus.mixins.json missing");
            JsonObject cfg = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            assertFalse(cfg.get("required").getAsBoolean(), "mixins config must set required=false");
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
