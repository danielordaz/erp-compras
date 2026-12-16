package es.meseta.erp.compras.client.dto;

/**
 * Producto de Inventario (I4) según el contrato v1.0 de Inventario.
 *
 * <p>Se modela el subconjunto de campos que Compras necesita para validar
 * que el producto existe y está activo. El resto de campos del contrato
 * ({@code categoriaId}, {@code precioCoste}, {@code precioVenta}, {@code iva},
 * {@code ubicacion}, {@code bajoMinimo}...) se ignoran al deserializar.</p>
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
