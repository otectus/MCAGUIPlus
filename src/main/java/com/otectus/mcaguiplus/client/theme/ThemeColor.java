package com.otectus.mcaguiplus.client.theme;

/**
 * Text and accent colour slots a theme can set under {@code "colors"} in theme.json.
 * Fallbacks are the vanilla-style defaults used when a key is missing.
 */
public enum ThemeColor {
    /** Header title and panel headings. */
    TITLE("title", 0xFF404040),
    /** Header subtitle (villager name, screen kind). */
    SUBTITLE("subtitle", 0xFF6B6B6B),
    TEXT("text", 0xFF404040),
    TEXT_MUTED("text_muted", 0xFF6B6B6B),
    HEADING("heading", 0xFF2B2B2B),
    /** Character sheet: villager name. */
    SHEET_NAME("sheet_name", 0xFF2B2B2B),
    /** Character sheet: row labels (Skin, Clothes, ...). */
    SHEET_LABEL("sheet_label", 0xFF6B6B6B),
    /** Character sheet: row values. */
    SHEET_VALUE("sheet_value", 0xFF404040),
    CARD_TITLE("card_title", 0xFF2B2B2B),
    CARD_TEXT("card_text", 0xFF4A4A4A),
    EMPTY_TEXT("empty_text", 0xFF6B6B6B),
    COUNTER("counter", 0xFF404040),
    /** Text drawn on the dark preview stage. */
    STAGE_TEXT("stage_text", 0xFFE0E0E0),
    STAGE_HINT("stage_hint", 0xFFA0A0A0),
    BADGE_TEXT("badge_text", 0xFFFFFFFF),
    BADGE_HEIGHT("badge_height", 0xFFAED4FF),
    BADGE_AGE("badge_age", 0xFFFFE08A),
    FIELD_TEXT("field_text", 0xFFE0E0E0),
    FIELD_HINT("field_hint", 0xFF707070),
    /** Gene meter fill (multiplied over the meter_fill sprite). */
    METER_FILL("meter_fill", 0xFF5DA0E0),
    /** Catalog: label over the item the villager currently wears. */
    CATALOG_CURRENT("catalog_current", 0xFFFFD84A),
    /** Destiny: large question text. */
    DESTINY_TITLE("destiny_title", 0xFF404040);

    private final String key;
    private final int fallback;

    ThemeColor(String key, int fallback) {
        this.key = key;
        this.fallback = fallback;
    }

    public String key() {
        return key;
    }

    public int fallback() {
        return fallback;
    }
}
