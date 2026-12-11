package com.pm.authservice.exception;

public class AdminUserNotFoundException extends RuntimeException {

    public AdminUserNotFoundException(String message) {
        super(message);
    }
}