package es.meseta.erp.compras.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Petición para aprobar un pedido pendiente (paquete C).
 *
 * @param aprobadorId empleado de RRHH que aprueba (I5): rol COMPRAS o
 *                    DIRECCION hasta el umbral; solo DIRECCION por encima
 */
public record AprobacionRequest(
        @NotNull @Positive Long aprobadorId
) {
}
