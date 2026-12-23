package com.otectus.mcaguiplus.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Client-side configuration for MCA GUI+.
 */
public final class McaGuiPlusConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue ENABLE_EDITOR;
    public static final ModConfigSpec.BooleanValue ENABLE_LIMITED_EDITOR;
    public static final ModConfigSpec.BooleanValue ENABLE_DESTINY;
    public static final ModConfigSpec.BooleanValue ENABLE_COMB_AND_NEEDLE;
    public static final ModConfigSpec.BooleanValue SHOW_CHARACTER_SHEET;
    public static final ModConfigSpec.BooleanValue AUTO_ROTATE_PREVIEW;
    public static final ModConfigSpec.BooleanValue FOLLOW_MOUSE_BY_DEFAULT;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.push("screens");
        ENABLE_EDITOR = builder
                .comment("Replace MCA's villager editor (villager editor item, /mca editor) with the MCA GUI+ layout.")
                .define("enableEditor", true);
        ENABLE_LIMITED_EDITOR = builder
                .comment("Replace MCA's limited player editor (name and model only) with the MCA GUI+ layout.")
                .define("enableLimitedEditor", true);
        ENABLE_DESTINY = builder
                .comment("Replace MCA's Destiny (character creation and starting location) screen with the MCA GUI+ layout.")
                .define("enableDestiny", true);
        ENABLE_COMB_AND_NEEDLE = builder
                .comment("Replace the comb and needle-and-thread pickers with the MCA GUI+ layout.")
                .define("enableCombAndNeedle", true);
        builder.pop();

        builder.push("layout");
        SHOW_CHARACTER_SHEET = builder
                .comment("Show the character sheet (personality, traits, appearance and genetics summary) when the window is wide enough.")
                .define("showCharacterSheet", true);
        AUTO_ROTATE_PREVIEW = builder
                .comment("Slowly turn the 3D preview while idle. It pauses for a few seconds after you drag, scroll or edit; the Spin button toggles it per screen.")
                .define("autoRotatePreview", true);
        FOLLOW_MOUSE_BY_DEFAULT = builder
                .comment("Let the preview's head follow the cursor (the Follow button toggles it per screen).")
                .define("followMouseByDefault", true);
        builder.pop();

        SPEC = builder.build();
    }

    private McaGuiPlusConfig() {}
}
