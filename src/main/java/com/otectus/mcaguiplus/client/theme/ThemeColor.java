package com.otectus.mcaguiplus.client.theme;

/**
 * Text and accent colour slots a theme can set under {@code "colors"} in theme.json.
 * Fallbacks are the vanilla-style defaults used when a key is missing.
 */
public enum ThemeColor {
    /** Header title and panel headings. */
    TITLE("title", 0xFFE3DFD4),
    /** Header subtitle (villager name, screen kind). */
    SUBTITLE("subtitle", 0xFFBDBAB1),
    TEXT("text", 0xFFE3DFD4),
    TEXT_MUTED("text_muted", 0xFFBDBAB1),
    HEADING("heading", 0xFFEDE8DD),
    /** Character sheet: villager name. */
    SHEET_NAME("sheet_name", 0xFFEDE8DD),
    /** Character sheet: row labels (Skin, Clothes, ...). */
    SHEET_LABEL("sheet_label", 0xFFBDBAB1),
    /** Character sheet: row values. */
    SHEET_VALUE("sheet_value", 0xFFE3DFD4),
    CARD_TITLE("card_title", 0xFFEDE8DD),
    CARD_TEXT("card_text", 0xFFD6D2C9),
    EMPTY_TEXT("empty_text", 0xFFBDBAB1),
    COUNTER("counter", 0xFFE3DFD4),
    /** Text drawn on the dark preview stage. */
    STAGE_TEXT("stage_text", 0xFFE3DFD4),
    STAGE_HINT("stage_hint", 0xFFBDBAB1),
    BADGE_TEXT("badge_text", 0xFFE3DFD4),
    BADGE_HEIGHT("badge_height", 0xFFACBBC7),
    BADGE_AGE("badge_age", 0xFFD0B58A),
    FIELD_TEXT("field_text", 0xFFE3DFD4),
    FIELD_HINT("field_hint", 0xFFBDBAB1),
    /** Gene meter fill (multiplied over the meter_fill sprite). */
    METER_FILL("meter_fill", 0xFFACBBC7),
    /** Catalog: label over the item the villager currently wears. */
    CATALOG_CURRENT("catalog_current", 0xFFC7B58E),
    /** Destiny: large question text. */
    DESTINY_TITLE("destiny_title", 0xFFE3DFD4);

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
