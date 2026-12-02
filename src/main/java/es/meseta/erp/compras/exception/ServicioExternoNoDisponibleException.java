package es.meseta.erp.compras.exception;

/**
 * Un microservicio del que depende Compras no responde o supera el timeout.
 * Se traducirá a HTTP 503.
 */
public class ServicioExternoNoDisponibleException extends RuntimeException {

    public ServicioExternoNoDisponibleException(String servicio, Throwable cause) {
        super("El servicio " + servicio + " no está disponible", cause);
    }

    public ServicioExternoNoDisponibleException(String message) {
        super(message);
    }
}
