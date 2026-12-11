package es.meseta.erp.compras.dto;

import es.meseta.erp.compras.model.EstadoPedidoCompra;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Pedido de compra devuelto por la API.
 */
public record PedidoCompraResponse(
        Long id,
        String numero,
        LocalDate fecha,
        LocalDate fechaEntregaPrevista,
        Long proveedorId,
        String proveedorNombre,
        Long solicitanteId,
        Long aprobadorId,
        EstadoPedidoCompra estado,
        BigDecimal total,
        List<LineaPedidoCompraResponse> lineas
) {
}
