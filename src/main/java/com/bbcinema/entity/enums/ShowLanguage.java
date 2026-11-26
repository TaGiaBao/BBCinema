package com.bbcinema.entity.enums;

public enum ShowLanguage {
    SUBTITLED("Phụ đề"),
    DUBBED("Lồng tiếng"),
    VIETNAMESE("Tiếng Việt");

    private final String label;

    ShowLanguage(String label) {
        this.label = label;
    }

    public String getLabel() {
        return com.bbcinema.config.I18n.label(this, label);
    }

    public static ShowLanguage defaultFor(String movieLanguage) {
        return movieLanguage != null && movieLanguage.toLowerCase().contains("việt") ? VIETNAMESE : SUBTITLED;
    }
}
