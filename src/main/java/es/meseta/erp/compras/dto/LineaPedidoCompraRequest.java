package es.meseta.erp.compras.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Línea de un pedido de compra en la petición.
 *
 * <p>No lleva precio: el precio unitario se toma del catálogo del proveedor,
 * porque solo se pueden pedir productos que estén en su catálogo.</p>
 */
public record LineaPedidoCompraRequest(
        @NotNull @Positive Long productoId,
        @NotNull @Positive Integer cantidad
) {
}
