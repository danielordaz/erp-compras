package es.meseta.erp.compras.dto;

import java.math.BigDecimal;

/**
 * Línea sugerida por la propuesta de reposición ({@code GET /api/reposicion/propuesta}).
 *
 * <p>{@code cantidadSugerida = 2 × stockMinimo − stockActual}. Los campos del
 * proveedor son {@code null} si ningún proveedor activo tiene el producto en
 * su catálogo: la línea se devuelve igualmente para avisar al usuario.</p>
 *
 * @param importe cantidadSugerida × precioCompra ({@code null} sin proveedor)
 */
public record PropuestaReposicionLineaResponse(
        Long productoId,
        String sku,
        String nombre,
        Integer stockActual,
        Integer stockMinimo,
        Integer cantidadSugerida,
        Long proveedorId,
        String proveedorNombre,
        String referenciaProveedor,
        BigDecimal precioCompra,
        Integer plazoEntregaDias,
        boolean preferente,
        BigDecimal importe
) {
}
