package es.meseta.erp.compras.exception;

/**
 * Se incumple una regla de negocio.
 * Se traducirá a HTTP 409.
 */
public class ReglaNegocioException extends RuntimeException {

    public ReglaNegocioException(String message) {
        super(message);
    }
}
