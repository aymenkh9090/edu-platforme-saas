package com.school.tenant.exception;

public class TenantInactiveException extends BusinessException {

    public TenantInactiveException(String slug) {
        super("Le tenant '" + slug + "' est inactif");
    }
}
