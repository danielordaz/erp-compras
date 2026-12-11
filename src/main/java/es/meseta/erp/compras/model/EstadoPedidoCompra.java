package es.meseta.erp.compras.model;

/**
 * Estados del ciclo de vida de un pedido de compra (figura 15 del enunciado).
 *
 * <pre>
 * BORRADOR -> PENDIENTE_APROBACION -> APROBADO -> ENVIADO -> RECIBIDO
 *     ^               |                  |
 *     +-- rechazar ---+                  +--> CANCELADO (también desde BORRADOR)
 * </pre>
 *
 * <p>El paquete B crea los pedidos en {@link #BORRADOR} y solo permite
 * editarlos en ese estado. Las transiciones (solicitar aprobación, aprobar,
 * rechazar, enviar, recibir y cancelar) pertenecen al paquete C.</p>
 */
public enum EstadoPedidoCompra {
    BORRADOR,
    PENDIENTE_APROBACION,
    APROBADO,
    ENVIADO,
    RECIBIDO,
    CANCELADO
}
