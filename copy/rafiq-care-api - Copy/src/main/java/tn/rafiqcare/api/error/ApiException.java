package tn.rafiqcare.api.error;

import org.springframework.http.HttpStatus;

/** Erreur métier : un statut HTTP, un code stable pour l'application mobile, un message lisible. */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    public ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public HttpStatus status() {
        return status;
    }

    public String code() {
        return code;
    }
}
