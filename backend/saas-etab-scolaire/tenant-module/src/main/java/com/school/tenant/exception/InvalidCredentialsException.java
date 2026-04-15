package com.school.tenant.exception;

public class InvalidCredentialsException extends BusinessException {

    public InvalidCredentialsException() {
        super("Email ou mot de passe incorrect");
    }
}
