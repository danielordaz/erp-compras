package es.meseta.erp.compras.service;

import es.meseta.erp.compras.dto.EstadisticasResponse;
import es.meseta.erp.compras.dto.EstadisticasResponse.KpisCompras;
import es.meseta.erp.compras.dto.EstadisticasResponse.PuntoDato;
import es.meseta.erp.compras.dto.EstadisticasResponse.SerieEstadistica;
import es.meseta.erp.compras.model.EstadoPedidoCompra;
import es.meseta.erp.compras.model.PedidoCompra;
import es.meseta.erp.compras.repository.PedidoCompraRepository;
import es.meseta.erp.compras.repository.ProveedorRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class EstadisticasService {

    private final PedidoCompraRepository pedidoCompraRepository;
    private final ProveedorRepository proveedorRepository;

    public EstadisticasService(
            PedidoCompraRepository pedidoCompraRepository,
            ProveedorRepository proveedorRepository) {
        this.pedidoCompraRepository = pedidoCompraRepository;
        this.proveedorRepository = proveedorRepository;
    }

    public EstadisticasResponse obtenerEstadisticas() {
        List<PedidoCompra> pedidos = pedidoCompraRepository.findAll();

        long totalPedidos = pedidos.size();
        long pedidosPendientesAprobacion = pedidos.stream()
                .filter(p -> p.getEstado() == EstadoPedidoCompra.PENDIENTE_APROBACION)
                .count();
        long proveedoresActivos = proveedorRepository.findByActivoTrue().size();

        BigDecimal importeTotalEstimado = pedidos.stream()
                .filter(p -> p.getEstado() != EstadoPedidoCompra.CANCELADO)
                .map(p -> p.getTotal() != null ? p.getTotal() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        // 1. Gasto por proveedor (excluyendo pedidos cancelados)
        Map<String, BigDecimal> gastoProveedorMap = new LinkedHashMap<>();
        pedidos.stream()
                .filter(p -> p.getEstado() != EstadoPedidoCompra.CANCELADO)
                .forEach(p -> {
                    String nombreProveedor = (p.getProveedor() != null && p.getProveedor().getRazonSocial() != null)
                            ? p.getProveedor().getRazonSocial()
                            : "Sin proveedor";
                    BigDecimal importe = p.getTotal() != null ? p.getTotal() : BigDecimal.ZERO;
                    gastoProveedorMap.merge(nombreProveedor, importe, BigDecimal::add);
                });

        List<PuntoDato> puntosGastoProveedor = gastoProveedorMap.entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue(Comparator.reverseOrder()))
                .map(e -> new PuntoDato(e.getKey(), e.getValue().setScale(2, RoundingMode.HALF_UP)))
                .toList();

        // 2. Gasto por mes (YYYY-MM, excluyendo cancelados)
        Map<YearMonth, BigDecimal> gastoMesMap = new TreeMap<>();
        pedidos.stream()
                .filter(p -> p.getEstado() != EstadoPedidoCompra.CANCELADO && p.getFecha() != null)
                .forEach(p -> {
                    YearMonth ym = YearMonth.from(p.getFecha());
                    BigDecimal importe = p.getTotal() != null ? p.getTotal() : BigDecimal.ZERO;
                    gastoMesMap.merge(ym, importe, BigDecimal::add);
                });

        List<PuntoDato> puntosGastoMes = gastoMesMap.entrySet().stream()
                .map(e -> new PuntoDato(e.getKey().toString(), e.getValue().setScale(2, RoundingMode.HALF_UP)))
                .toList();

        // 3. Pedidos pendientes de aprobar (desglosado o total actual en PENDIENTE_APROBACION)
        List<PuntoDato> puntosPendientesAprobar = List.of(
                new PuntoDato(
                        EstadoPedidoCompra.PENDIENTE_APROBACION.name(),
                        BigDecimal.valueOf(pedidosPendientesAprobacion)
                )
        );

        // 4. Plazo medio de entrega en días por proveedor (para pedidos con fecha y fechaRecepcion)
        Map<String, List<Long>> diasPorProveedor = new LinkedHashMap<>();
        pedidos.stream()
                .filter(p -> p.getFecha() != null && p.getFechaRecepcion() != null)
                .forEach(p -> {
                    String nombreProveedor = (p.getProveedor() != null && p.getProveedor().getRazonSocial() != null)
                            ? p.getProveedor().getRazonSocial()
                            : "Sin proveedor";
                    long dias = Math.max(0L, ChronoUnit.DAYS.between(p.getFecha(), p.getFechaRecepcion()));
                    diasPorProveedor.computeIfAbsent(nombreProveedor, k -> new java.util.ArrayList<>()).add(dias);
                });

        List<PuntoDato> puntosPlazoMedio = diasPorProveedor.entrySet().stream()
                .map(e -> {
                    double media = e.getValue().stream().mapToLong(Long::longValue).average().orElse(0.0);
                    return new PuntoDato(
                            e.getKey(),
                            BigDecimal.valueOf(media).setScale(2, RoundingMode.HALF_UP)
                    );
                })
                .toList();

        KpisCompras kpis = new KpisCompras(
                totalPedidos,
                pedidosPendientesAprobacion,
                proveedoresActivos,
                importeTotalEstimado
        );

        List<SerieEstadistica> series = List.of(
                new SerieEstadistica("gasto_por_proveedor", "Gasto por proveedor", puntosGastoProveedor),
                new SerieEstadistica("gasto_por_mes", "Gasto por mes", puntosGastoMes),
                new SerieEstadistica("pedidos_pendientes_aprobar", "Pedidos pendientes de aprobar", puntosPendientesAprobar),
                new SerieEstadistica("plazo_medio_entrega", "Plazo medio de entrega (días)", puntosPlazoMedio)
        );

        return new EstadisticasResponse("compras", Instant.now(), kpis, series);
    }
}