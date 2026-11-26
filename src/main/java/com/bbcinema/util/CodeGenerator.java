package com.bbcinema.util;

import java.security.SecureRandom;

public final class CodeGenerator {

    private static final char[] ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789".toCharArray();
    private static final SecureRandom RANDOM = new SecureRandom();
    public static final String MEMBER_CODE_PREFIX = "BB";

    private CodeGenerator() {
    }

    public static String bookingCode() {
        return random(8);
    }

    public static String memberCode() {
        return MEMBER_CODE_PREFIX + random(8);
    }

    public static boolean isMemberCode(String text) {
        return text != null && text.matches(MEMBER_CODE_PREFIX + "[ABCDEFGHJKMNPQRSTUVWXYZ2-9]{8}");
    }

    public static String random(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(ALPHABET[RANDOM.nextInt(ALPHABET.length)]);
        }
        return sb.toString();
    }
}
