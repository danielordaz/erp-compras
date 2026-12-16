package es.meseta.erp.compras.client.dto;

/**
 * Movimiento de stock que Compras envía a Inventario al recibir mercancía
 * (I4, {@code POST /api/movimientos}).
 *
 * <p>Compras solo registra movimientos de tipo {@code ENTRADA}, uno por línea
 * del pedido, con {@code referenciaExterna} = número del pedido de compra
 * (PC-2026-0007) para que Inventario sepa qué pedido lo originó.</p>
 */
public record MovimientoDTO(
        Long productoId,
        String tipo,
        Integer cantidad,
        String referenciaExterna,
        String observaciones
) {

    public static final String ENTRADA = "ENTRADA";

    public static MovimientoDTO entrada(Long productoId, int cantidad, String numeroPedido, String observaciones) {
        return new MovimientoDTO(productoId, ENTRADA, cantidad, numeroPedido, observaciones);
    }
}
