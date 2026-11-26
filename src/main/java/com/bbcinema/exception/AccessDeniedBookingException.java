package com.bbcinema.exception;

public class AccessDeniedBookingException extends RuntimeException {

    public AccessDeniedBookingException() {
        super("Bạn không có quyền xem đơn đặt vé này.");
    }
}
