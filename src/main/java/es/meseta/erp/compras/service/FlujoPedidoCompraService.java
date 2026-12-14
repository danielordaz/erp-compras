package es.meseta.erp.compras.service;

import es.meseta.erp.compras.client.InventarioClient;
import es.meseta.erp.compras.client.RrhhClient;
import es.meseta.erp.compras.client.dto.EmpleadoDTO;
import es.meseta.erp.compras.client.dto.MovimientoDTO;
import es.meseta.erp.compras.dto.LineaRecepcionRequest;
import es.meseta.erp.compras.dto.PedidoCompraResponse;
import es.meseta.erp.compras.dto.RecepcionRequest;
import es.meseta.erp.compras.exception.RecursoNoEncontradoException;
import es.meseta.erp.compras.exception.ReglaNegocioException;
import es.meseta.erp.compras.model.EstadoPedidoCompra;
import es.meseta.erp.compras.model.LineaPedidoCompra;
import es.meseta.erp.compras.model.PedidoCompra;
import es.meseta.erp.compras.repository.PedidoCompraRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Flujo de aprobación y recepción de los pedidos de compra (paquete C).
 *
 * <p>Transiciones (ver {@link EstadoPedidoCompra#siguientes()}):</p>
 * <ul>
 *   <li>{@code solicitar-aprobacion}: BORRADOR → PENDIENTE_APROBACION.</li>
 *   <li>{@code aprobar}: PENDIENTE_APROBACION → APROBADO. El aprobador se
 *       valida en RRHH (I5) según el umbral de {@link PoliticaAprobacion}.</li>
 *   <li>{@code rechazar}: PENDIENTE_APROBACION → BORRADOR, con motivo.</li>
 *   <li>{@code enviar}: APROBADO → ENVIADO.</li>
 *   <li>{@code recibir}: ENVIADO → RECIBIDO; registra una ENTRADA por línea
 *       en Inventario (I4) con referenciaExterna = número del pedido.</li>
 *   <li>{@code cancelar}: BORRADOR o APROBADO → CANCELADO.</li>
 * </ul>
 * <p>Una transición no permitida devuelve 409.</p>
 */
@Service
public class FlujoPedidoCompraService {

    private final PedidoCompraRepository pedidoRepository;
    private final RrhhClient rrhhClient;
    private final InventarioClient inventarioClient;
    private final PoliticaAprobacion politica;
    private final PedidoCompraMapper mapper;
    private final TransactionTemplate tx;
    private final Clock clock;

    @Autowired
    public FlujoPedidoCompraService(PedidoCompraRepository pedidoRepository,
            RrhhClient rrhhClient,
            InventarioClient inventarioClient,
            PoliticaAprobacion politica,
            PedidoCompraMapper mapper,
            PlatformTransactionManager transactionManager) {
        this(pedidoRepository, rrhhClient, inventarioClient, politica, mapper,
                new TransactionTemplate(transactionManager), Clock.systemDefaultZone());
    }

    /** Constructor para tests: permite fijar la fecha y la transacción. */
    FlujoPedidoCompraService(PedidoCompraRepository pedidoRepository,
            RrhhClient rrhhClient,
            InventarioClient inventarioClient,
            PoliticaAprobacion politica,
            PedidoCompraMapper mapper,
            TransactionTemplate tx,
            Clock clock) {
        this.pedidoRepository = pedidoRepository;
        this.rrhhClient = rrhhClient;
        this.inventarioClient = inventarioClient;
        this.politica = politica;
        this.mapper = mapper;
        this.tx = tx;
        this.clock = clock;
    }

    // ------------------------------------------------------------ aprobación

    @Transactional
    public PedidoCompraResponse solicitarAprobacion(Long id) {
        PedidoCompra pedido = buscar(id);
        cambiarEstado(pedido, EstadoPedidoCompra.PENDIENTE_APROBACION, "solicitar la aprobación de");
        if (pedido.getLineas().isEmpty()) {
            throw new ReglaNegocioException("El pedido " + pedido.getNumero() + " no tiene líneas");
        }
        pedido.setMotivoRechazo(null);
        return mapper.toResponse(pedido);
    }

    @Transactional
    public PedidoCompraResponse aprobar(Long id, Long aprobadorId) {
        PedidoCompra pedido = buscar(id);
        comprobarTransicion(pedido, EstadoPedidoCompra.APROBADO, "aprobar");
        validarAprobador(aprobadorId, pedido.getTotal());

        pedido.setEstado(EstadoPedidoCompra.APROBADO);
        pedido.setAprobadorId(aprobadorId);
        pedido.setMotivoRechazo(null);
        return mapper.toResponse(pedido);
    }

    @Transactional
    public PedidoCompraResponse rechazar(Long id, Long aprobadorId, String motivo) {
        PedidoCompra pedido = buscar(id);
        comprobarTransicion(pedido, EstadoPedidoCompra.BORRADOR, "rechazar");
        EmpleadoDTO aprobador = validarAprobador(aprobadorId, pedido.getTotal());

        pedido.setEstado(EstadoPedidoCompra.BORRADOR);
        pedido.setAprobadorId(null);
        pedido.setMotivoRechazo(aprobador.nombreCompleto() + ": " + motivo.trim());
        return mapper.toResponse(pedido);
    }

    @Transactional
    public PedidoCompraResponse enviar(Long id) {
        PedidoCompra pedido = buscar(id);
        cambiarEstado(pedido, EstadoPedidoCompra.ENVIADO, "enviar");
        return mapper.toResponse(pedido);
    }

    @Transactional
    public PedidoCompraResponse cancelar(Long id) {
        PedidoCompra pedido = buscar(id);
        cambiarEstado(pedido, EstadoPedidoCompra.CANCELADO, "cancelar");
        return mapper.toResponse(pedido);
    }

    /**
     * I5: el aprobador existe y está activo en RRHH y su rol le permite
     * aprobar ese importe.
     */
    EmpleadoDTO validarAprobador(Long aprobadorId, BigDecimal total) {
        EmpleadoDTO empleado = rrhhClient.obtenerEmpleado(aprobadorId);
        if (empleado == null || empleado.id() == null) {
            throw new RecursoNoEncontradoException("No existe en RRHH el empleado con id " + aprobadorId);
        }
        if (!empleado.estaActivo()) {
            throw new ReglaNegocioException("El aprobador " + empleado.nombreCompleto() + " no está activo en RRHH");
        }

        String rol = empleado.rol() == null ? "" : empleado.rol().trim().toUpperCase();
        Set<String> permitidos = politica.rolesAprobadores(total);
        if (!permitidos.contains(rol)) {
            String regla = politica.requiereDireccion(total)
                    ? "los pedidos de más de " + politica.getUmbral() + " € solo los aprueba DIRECCION"
                    : "solo pueden aprobar los roles COMPRAS o DIRECCION";
            throw new ReglaNegocioException("El empleado " + empleado.nombreCompleto() + " tiene rol "
                    + (rol.isEmpty() ? "desconocido" : rol) + "; " + regla);
        }
        return empleado;
    }

    // ------------------------------------------------------------- recepción

    /**
     * Recibe la mercancía de un pedido ENVIADO.
     *
     * <p>No es una única transacción a propósito: Inventario es otro servicio y
     * no participa en nuestra transacción. Por eso cada línea se confirma justo
     * después de que Inventario acepte su ENTRADA. Si Inventario falla a mitad,
     * las líneas ya enviadas quedan como recibidas y al reintentar solo se
     * envía lo que falta, sin duplicar entradas.</p>
     */
    public PedidoCompraResponse recibir(Long id, RecepcionRequest request) {
        RecepcionPlanificada plan = tx.execute(estado -> planificarRecepcion(id, request));

        for (Map.Entry<Long, Integer> entrada : plan.unidadesPorLinea().entrySet()) {
            Long lineaId = entrada.getKey();
            int unidades = entrada.getValue();
            Long productoId = plan.productoPorLinea().get(lineaId);

            inventarioClient.registrarMovimiento(MovimientoDTO.entrada(
                    productoId, unidades, plan.numero(), "Recepción del pedido de compra " + plan.numero()));

            tx.executeWithoutResult(estado -> buscarLinea(buscar(id), lineaId).registrarRecepcion(unidades));
        }

        return tx.execute(estado -> {
            PedidoCompra pedido = buscar(id);
            if (pedido.estaCompletamenteRecibido()) {
                pedido.setEstado(EstadoPedidoCompra.RECIBIDO);
                pedido.setFechaRecepcion(LocalDate.now(clock));
            }
            return mapper.toResponse(pedido);
        });
    }

    /** Valida la petición sin tocar nada y decide cuántas unidades entran por línea. */
    private RecepcionPlanificada planificarRecepcion(Long id, RecepcionRequest request) {
        PedidoCompra pedido = buscar(id);
        comprobarTransicion(pedido, EstadoPedidoCompra.RECIBIDO, "recibir");

        Map<Long, LineaPedidoCompra> lineas = pedido.getLineas().stream()
                .collect(Collectors.toMap(LineaPedidoCompra::getId, Function.identity()));
        Map<Long, Integer> unidades = new LinkedHashMap<>();

        if (request == null || request.esCompleta()) {
            lineas.values().stream()
                    .filter(linea -> !linea.estaCompleta())
                    .forEach(linea -> unidades.put(linea.getId(), linea.getCantidadPendiente()));
        } else {
            for (LineaRecepcionRequest peticion : request.lineas()) {
                LineaPedidoCompra linea = lineas.get(peticion.lineaId());
                if (linea == null) {
                    throw new ReglaNegocioException("La línea " + peticion.lineaId()
                            + " no pertenece al pedido " + pedido.getNumero());
                }
                if (unidades.containsKey(linea.getId())) {
                    throw new ReglaNegocioException("La línea " + linea.getId() + " aparece repetida");
                }
                if (peticion.cantidad() > linea.getCantidadPendiente()) {
                    throw new ReglaNegocioException("Del producto " + linea.getProductoId() + " quedan "
                            + linea.getCantidadPendiente() + " uds. pendientes y se intentan recibir "
                            + peticion.cantidad());
                }
                if (peticion.cantidad() > 0) {
                    unidades.put(linea.getId(), peticion.cantidad());
                }
            }
        }

        if (unidades.isEmpty()) {
            throw new ReglaNegocioException("No hay unidades que recibir en el pedido " + pedido.getNumero());
        }

        Map<Long, Long> productos = new HashMap<>();
        unidades.keySet().forEach(lineaId -> productos.put(lineaId, lineas.get(lineaId).getProductoId()));
        return new RecepcionPlanificada(pedido.getNumero(), unidades, productos);
    }

    private record RecepcionPlanificada(String numero, Map<Long, Integer> unidadesPorLinea,
            Map<Long, Long> productoPorLinea) {
    }

    // ---------------------------------------------------------------- ayudas

    private void cambiarEstado(PedidoCompra pedido, EstadoPedidoCompra destino, String accion) {
        comprobarTransicion(pedido, destino, accion);
        pedido.setEstado(destino);
    }

    private void comprobarTransicion(PedidoCompra pedido, EstadoPedidoCompra destino, String accion) {
        EstadoPedidoCompra actual = pedido.getEstado();
        if (!actual.puedePasarA(destino)) {
            throw new ReglaNegocioException("No se puede " + accion + " el pedido " + pedido.getNumero()
                    + " porque está en estado " + actual + permitidas(actual));
        }
    }

    private String permitidas(EstadoPedidoCompra estado) {
        if (estado.esFinal()) {
            return " (estado final)";
        }
        List<String> nombres = new ArrayList<>();
        estado.siguientes().forEach(e -> nombres.add(e.name()));
        return " (desde ahí solo puede pasar a " + String.join(" o ", nombres) + ")";
    }

    private LineaPedidoCompra buscarLinea(PedidoCompra pedido, Long lineaId) {
        return pedido.getLineas().stream()
                .filter(linea -> linea.getId().equals(lineaId))
                .findFirst()
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la línea " + lineaId));
    }

    private PedidoCompra buscar(Long id) {
        return pedidoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el pedido de compra con id " + id));
    }
}
