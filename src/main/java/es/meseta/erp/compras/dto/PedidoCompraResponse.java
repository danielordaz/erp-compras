package es.meseta.erp.compras.dto;

import es.meseta.erp.compras.model.EstadoPedidoCompra;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Pedido de compra devuelto por la API.
 *
 * @param fechaRecepcion  fecha en la que se completó la recepción (paquete C)
 * @param motivoRechazo   motivo del último rechazo, si lo hubo (paquete C)
 * @param requiereDireccion true si el total supera el umbral de aprobación y
 *                          solo puede aprobarlo alguien con rol DIRECCION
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
        LocalDate fechaRecepcion,
        String motivoRechazo,
        boolean requiereDireccion,
        List<LineaPedidoCompraResponse> lineas
) {
}
