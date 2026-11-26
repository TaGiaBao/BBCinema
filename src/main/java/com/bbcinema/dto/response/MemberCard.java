package com.bbcinema.dto.response;

public record MemberCard(
        String fullName,
        String memberCode,
        String maskedPhone,
        String tier,
        String tierLabel,
        int discountPercent,
        Integer age,
        String matchedBy) {
}
