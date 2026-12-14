package es.meseta.erp.compras.model;

import java.util.EnumSet;
import java.util.Set;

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
 * rechazar, enviar, recibir y cancelar) son del paquete C y se comprueban
 * con {@link #puedePasarA(EstadoPedidoCompra)}.</p>
 */
public enum EstadoPedidoCompra {
    BORRADOR,
    PENDIENTE_APROBACION,
    APROBADO,
    ENVIADO,
    RECIBIDO,
    CANCELADO;

    /** Estados a los que se puede pasar desde este (tabla de transiciones). */
    public Set<EstadoPedidoCompra> siguientes() {
        return switch (this) {
            case BORRADOR -> EnumSet.of(PENDIENTE_APROBACION, CANCELADO);
            case PENDIENTE_APROBACION -> EnumSet.of(APROBADO, BORRADOR);
            case APROBADO -> EnumSet.of(ENVIADO, CANCELADO);
            case ENVIADO -> EnumSet.of(RECIBIDO);
            case RECIBIDO, CANCELADO -> EnumSet.noneOf(EstadoPedidoCompra.class);
        };
    }

    public boolean puedePasarA(EstadoPedidoCompra destino) {
        return siguientes().contains(destino);
    }

    /** RECIBIDO y CANCELADO cierran el pedido: ya no admiten cambios. */
    public boolean esFinal() {
        return siguientes().isEmpty();
    }
}
