package es.meseta.erp.compras.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record EstadisticasResponse(
        String modulo,
        Instant generadoEn,
        KpisCompras kpis,
        List<SerieEstadistica> series
) {
    public record KpisCompras(
            long totalPedidos,
            long pedidosPendientesAprobacion,
            long proveedoresActivos,
            BigDecimal importeTotalEstimado
    ) {}

    public record SerieEstadistica(
            String clave,
            String etiqueta,
            List<PuntoDato> puntos
    ) {}

    public record PuntoDato(
            String etiqueta,
            BigDecimal valor
    ) {}
}