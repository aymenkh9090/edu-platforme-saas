package com.school.tenant.exception;

public class DuplicateSlugException extends BusinessException {

    public DuplicateSlugException(String slug) {
        super("Le slug '" + slug + "' est deja utilise");
    }
}
