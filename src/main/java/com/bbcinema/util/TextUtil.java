package com.bbcinema.util;

public final class TextUtil {

    private TextUtil() {
    }

    public static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }
}
