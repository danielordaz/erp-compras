package es.meseta.erp.compras.dto;

import java.math.BigDecimal;

/**
 * Proveedor de un producto para la integración I8 (Inventario).
 */
public record CatalogoProductoResponse(
        Long proveedorId,
        String cif,
        String razonSocial,
        Long productoId,
        String referenciaProveedor,
        BigDecimal precioCompra,
        Integer plazoEntregaDias,
        boolean preferente
) {
}
