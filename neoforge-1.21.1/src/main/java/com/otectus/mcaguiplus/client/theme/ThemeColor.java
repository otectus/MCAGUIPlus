package com.otectus.mcaguiplus.client.theme;

/**
 * Text and accent colour slots a theme can set under {@code "colors"} in theme.json.
 */
public enum ThemeColor {
    TITLE("title", 0xFFE3DFD4),
    SUBTITLE("subtitle", 0xFFBDBAB1),
    TEXT("text", 0xFFE3DFD4),
    TEXT_MUTED("text_muted", 0xFFBDBAB1),
    HEADING("heading", 0xFFEDE8DD),
    SHEET_NAME("sheet_name", 0xFFEDE8DD),
    SHEET_LABEL("sheet_label", 0xFFBDBAB1),
    SHEET_VALUE("sheet_value", 0xFFE3DFD4),
    CARD_TITLE("card_title", 0xFFEDE8DD),
    CARD_TEXT("card_text", 0xFFD6D2C9),
    EMPTY_TEXT("empty_text", 0xFFBDBAB1),
    COUNTER("counter", 0xFFE3DFD4),
    STAGE_TEXT("stage_text", 0xFFE3DFD4),
    STAGE_HINT("stage_hint", 0xFFBDBAB1),
    BADGE_TEXT("badge_text", 0xFFE3DFD4),
    BADGE_HEIGHT("badge_height", 0xFFACBBC7),
    BADGE_AGE("badge_age", 0xFFD0B58A),
    FIELD_TEXT("field_text", 0xFFE3DFD4),
    FIELD_HINT("field_hint", 0xFFBDBAB1),
    METER_FILL("meter_fill", 0xFFACBBC7),
    CATALOG_CURRENT("catalog_current", 0xFFC7B58E),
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
