package com.bbcinema.service.event;

public record PasswordResetRequestedEvent(String email, String fullName, String link) {
}
