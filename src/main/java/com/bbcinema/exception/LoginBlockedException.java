package com.bbcinema.exception;

import com.bbcinema.security.LoginAttemptService;

public class LoginBlockedException extends RuntimeException {

    public LoginBlockedException() {
        super(LoginAttemptService.BLOCKED_MESSAGE);
    }
}
