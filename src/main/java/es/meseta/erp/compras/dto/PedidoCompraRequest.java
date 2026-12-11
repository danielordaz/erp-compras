package es.meseta.erp.compras.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;
import java.util.List;

/**
 * Petición para crear o modificar (en BORRADOR) un pedido de compra.
 *
 * @param fechaEntregaPrevista opcional; si no se indica se calcula como
 *                             hoy + el mayor plazo de entrega de las líneas
 */
public record PedidoCompraRequest(
        @NotNull @Positive Long proveedorId,
        @NotNull @Positive Long solicitanteId,
        LocalDate fechaEntregaPrevista,
        @NotEmpty(message = "el pedido debe tener al menos una línea") List<@Valid @NotNull LineaPedidoCompraRequest> lineas
) {
}
