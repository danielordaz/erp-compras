package es.meseta.erp.compras.dto;

import java.time.LocalDateTime;

/**
 * Cuerpo común de error de la API.
 */
public record ErrorResponse(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        String path
) {
}
