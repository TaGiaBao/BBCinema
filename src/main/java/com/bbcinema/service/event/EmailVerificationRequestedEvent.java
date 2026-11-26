package com.bbcinema.service.event;

public record EmailVerificationRequestedEvent(String email, String fullName, String link) {
}
