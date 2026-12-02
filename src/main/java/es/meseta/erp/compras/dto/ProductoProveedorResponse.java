package es.meseta.erp.compras.dto;

import java.math.BigDecimal;

/**
 * Línea de catálogo devuelta por la API.
 */
public record ProductoProveedorResponse(
        Long id,
        Long proveedorId,
        Long productoId,
        String referenciaProveedor,
        BigDecimal precioCompra,
        Integer plazoEntregaDias,
        boolean preferente
) {
}
