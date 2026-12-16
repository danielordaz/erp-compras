package es.meseta.erp.compras.client;

import es.meseta.erp.compras.client.dto.MovimientoDTO;
import es.meseta.erp.compras.client.dto.ProductoDTO;
import java.util.List;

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

    /**
     * Registra un movimiento de stock en Inventario ({@code POST /api/movimientos}).
     * Compras lo usa para las ENTRADAS al recibir un pedido (paquete C).
     *
     * @throws es.meseta.erp.compras.exception.RecursoNoEncontradoException si el producto no existe
     * @throws es.meseta.erp.compras.exception.ReglaNegocioException si Inventario rechaza el movimiento
     * @throws es.meseta.erp.compras.exception.ServicioExternoNoDisponibleException si Inventario no responde
     */
    void registrarMovimiento(MovimientoDTO movimiento);

    /**
     * Productos con {@code stockActual < stockMinimo}
     * ({@code GET /api/productos/bajo-minimo}). Lo usa la propuesta de
     * reposición del paquete B.
     *
     * @throws es.meseta.erp.compras.exception.ServicioExternoNoDisponibleException si Inventario no responde
     */
    List<ProductoDTO> listarBajoMinimo();
}
