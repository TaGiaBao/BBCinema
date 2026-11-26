package com.bbcinema.entity.enums;

public enum Role {
    USER("Thành viên"),
    STAFF("Nhân viên"),
    MANAGER("Quản lý quầy"),
    ADMIN("Quản lý tổng");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return com.bbcinema.config.I18n.label(this, label);
    }

    public String authority() {
        return "ROLE_" + name();
    }

    public boolean isInternal() {
        return this == STAFF || this == MANAGER || this == ADMIN;
    }
}
