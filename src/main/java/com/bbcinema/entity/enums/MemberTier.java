package com.bbcinema.entity.enums;

public enum MemberTier {
    STANDARD("Thành viên"),
    SILVER("Bạc"),
    GOLD("Vàng"),
    DIAMOND("Kim cương");

    private final String label;

    MemberTier(String label) {
        this.label = label;
    }

    public String getLabel() {
        return com.bbcinema.config.I18n.label(this, label);
    }
}
