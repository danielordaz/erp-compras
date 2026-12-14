package es.meseta.erp.compras.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Petición para rechazar un pedido pendiente (paquete C). El pedido vuelve a
 * BORRADOR para que el solicitante lo corrija.
 *
 * @param aprobadorId quien rechaza; debe poder aprobar ese importe (I5)
 * @param motivo      obligatorio, se muestra al solicitante
 */
public record RechazoRequest(
        @NotNull @Positive Long aprobadorId,
        @NotBlank(message = "indica el motivo del rechazo") @Size(max = 500) String motivo
) {
}
