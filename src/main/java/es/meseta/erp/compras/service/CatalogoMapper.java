package es.meseta.erp.compras.service;

import es.meseta.erp.compras.dto.CatalogoProductoResponse;
import es.meseta.erp.compras.dto.ProductoProveedorResponse;
import es.meseta.erp.compras.model.ProductoProveedor;
import org.springframework.stereotype.Component;

/**
 * Convierte entidades de catálogo en DTOs de la API.
 */
@Component
public class CatalogoMapper {

    public ProductoProveedorResponse toResponse(ProductoProveedor producto) {
        return new ProductoProveedorResponse(
                producto.getId(),
                producto.getProveedor().getId(),
                producto.getProductoId(),
                producto.getReferenciaProveedor(),
                producto.getPrecioCompra(),
                producto.getPlazoEntregaDias(),
                producto.isPreferente()
        );
    }

    public CatalogoProductoResponse toCatalogoProducto(ProductoProveedor producto) {
        String proveedorNombre = producto.getProveedor().getRazonSocial();
        return new CatalogoProductoResponse(
                producto.getProveedor().getId(),
                producto.getProveedor().getCif(),
                proveedorNombre,
                proveedorNombre,
                producto.getProductoId(),
                producto.getReferenciaProveedor(),
                producto.getPrecioCompra(),
                producto.getPlazoEntregaDias(),
                producto.isPreferente()
        );
    }
}
