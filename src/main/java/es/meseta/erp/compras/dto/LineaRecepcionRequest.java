package es.meseta.erp.compras.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * Unidades que llegan de una línea del pedido.
 *
 * @param lineaId  id de la línea del pedido (no del producto)
 * @param cantidad unidades recibidas ahora; 0 si de esa línea no llega nada
 */
public record LineaRecepcionRequest(
        @NotNull @Positive Long lineaId,
        @NotNull @PositiveOrZero Integer cantidad
) {
}
