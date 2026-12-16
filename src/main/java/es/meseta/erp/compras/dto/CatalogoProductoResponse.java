package es.meseta.erp.compras.dto;

import java.math.BigDecimal;

/**
 * Proveedor de un producto para la integración I8 (Inventario).
 *
 * <p>El contrato v1.0 de Inventario usa {@code proveedorNombre}. Se mantiene
 * también {@code razonSocial} para no romper a otros consumidores.</p>
 */
public record CatalogoProductoResponse(
        Long proveedorId,
        String cif,
        String razonSocial,
        String proveedorNombre,
        Long productoId,
        String referenciaProveedor,
        BigDecimal precioCompra,
        Integer plazoEntregaDias,
        boolean preferente
) {
}
