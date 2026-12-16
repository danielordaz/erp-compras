package es.meseta.erp.compras.dto;

import java.math.BigDecimal;

/**
 * Línea de un pedido de compra devuelta por la API.
 *
 * @param referenciaProveedor referencia del producto en el catálogo del proveedor
 *                            ({@code null} si se ha quitado después del catálogo)
 * @param importe             cantidad × precio unitario, 2 decimales
 */
public record LineaPedidoCompraResponse(
        Long id,
        Long productoId,
        String referenciaProveedor,
        Integer cantidad,
        Integer cantidadRecibida,
        BigDecimal precioUnitario,
        BigDecimal importe
) {
}
