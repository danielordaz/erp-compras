package es.meseta.erp.compras.client;

import es.meseta.erp.compras.client.dto.ProductoDTO;

/**
 * Cliente REST hacia Inventario (integración I4).
 */
public interface InventarioClient {

    /**
     * Obtiene un producto por su identificador.
     *
     * @throws es.meseta.erp.compras.exception.RecursoNoEncontradoException si no existe
     * @throws es.meseta.erp.compras.exception.ServicioExternoNoDisponibleException si Inventario no responde
     */
    ProductoDTO obtenerProducto(Long id);
}
