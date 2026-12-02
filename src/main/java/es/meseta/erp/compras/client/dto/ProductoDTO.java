package es.meseta.erp.compras.client.dto;

/**
 * Producto tal y como lo devuelve Inventario (I4).
 *
 * <p>DTO provisional: los nombres exactos se ajustarán cuando Inventario
 * publique su contrato OpenAPI.</p>
 */
public record ProductoDTO(
        Long id,
        String sku,
        String nombre,
        String descripcion,
        Integer stockActual,
        Integer stockMinimo,
        boolean activo
) {
}
