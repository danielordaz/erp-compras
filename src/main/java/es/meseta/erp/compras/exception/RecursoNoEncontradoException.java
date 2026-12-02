package es.meseta.erp.compras.exception;

/**
 * Recurso inexistente en Compras o en un servicio externo.
 * Se traducirá a HTTP 404.
 */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String message) {
        super(message);
    }
}
