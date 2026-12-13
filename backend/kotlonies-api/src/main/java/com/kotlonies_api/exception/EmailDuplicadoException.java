package com.kotlonies_api.exception;

public class EmailDuplicadoException extends RecursoDuplicadoException {

    public EmailDuplicadoException(String email) {
        super("Ya existe un usuario con el correo " + email);
    }
}
