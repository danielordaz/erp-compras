package es.meseta.erp.compras.service;

import es.meseta.erp.compras.client.RrhhClient;
import es.meseta.erp.compras.client.dto.EmpleadoDTO;
import es.meseta.erp.compras.dto.LineaPedidoCompraRequest;
import es.meseta.erp.compras.dto.PedidoCompraRequest;
import es.meseta.erp.compras.dto.PedidoCompraResponse;
import es.meseta.erp.compras.exception.RecursoNoEncontradoException;
import es.meseta.erp.compras.exception.ReglaNegocioException;
import es.meseta.erp.compras.model.EstadoPedidoCompra;
import es.meseta.erp.compras.model.LineaPedidoCompra;
import es.meseta.erp.compras.model.PedidoCompra;
import es.meseta.erp.compras.model.ProductoProveedor;
import es.meseta.erp.compras.model.Proveedor;
import es.meseta.erp.compras.repository.PedidoCompraRepository;
import es.meseta.erp.compras.repository.ProveedorRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lógica de negocio de los pedidos de compra (paquete B).
 *
 * <p>Reglas que aplica:</p>
 * <ul>
 *   <li>El proveedor debe existir (404) y estar activo (409).</li>
 *   <li>Solo se pueden pedir productos del catálogo de ese proveedor (409);
 *       el precio unitario se copia del catálogo.</li>
 *   <li>Un producto no puede repetirse en dos líneas (409).</li>
 *   <li>I5: el solicitante debe existir en RRHH (404), estar activo y tener rol
 *       COMPRAS o DIRECCION (409). Si RRHH no responde, 503.</li>
 *   <li>Total = Σ cantidad × precio, HALF_UP a 2 decimales.</li>
 *   <li>Numeración correlativa por año: PC-2026-0001, PC-2026-0002...</li>
 *   <li>Solo se edita en BORRADOR (409).</li>
 * </ul>
 */
@Service
public class PedidoCompraService {

    static final Set<String> ROLES_SOLICITANTE = Set.of("COMPRAS", "DIRECCION");

    private final PedidoCompraRepository pedidoRepository;
    private final ProveedorRepository proveedorRepository;
    private final RrhhClient rrhhClient;
    private final PedidoCompraMapper mapper;
    private final Clock clock;

    @Autowired
    public PedidoCompraService(PedidoCompraRepository pedidoRepository,
            ProveedorRepository proveedorRepository,
            RrhhClient rrhhClient,
            PedidoCompraMapper mapper) {
        this(pedidoRepository, proveedorRepository, rrhhClient, mapper, Clock.systemDefaultZone());
    }

    /** Constructor para tests: permite fijar la fecha de hoy. */
    PedidoCompraService(PedidoCompraRepository pedidoRepository,
            ProveedorRepository proveedorRepository,
            RrhhClient rrhhClient,
            PedidoCompraMapper mapper,
            Clock clock) {
        this.pedidoRepository = pedidoRepository;
        this.proveedorRepository = proveedorRepository;
        this.rrhhClient = rrhhClient;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<PedidoCompraResponse> listar(EstadoPedidoCompra estado, Long proveedorId) {
        Specification<PedidoCompra> spec = Specification.unrestricted();

        if (estado != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("estado"), estado));
        }
        if (proveedorId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("proveedor").get("id"), proveedorId));
        }

        return pedidoRepository.findAll(spec, Sort.by(Sort.Direction.DESC, "id"))
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PedidoCompraResponse obtener(Long id) {
        return mapper.toResponse(buscar(id));
    }

    @Transactional
    public PedidoCompraResponse crear(PedidoCompraRequest request) {
        validarLineasSinDuplicados(request.lineas());
        Proveedor proveedor = buscarProveedorActivo(request.proveedorId());
        List<LineaPedidoCompra> lineas = construirLineas(proveedor, request.lineas());
        validarSolicitante(request.solicitanteId());

        LocalDate hoy = LocalDate.now(clock);
        PedidoCompra pedido = new PedidoCompra(
                siguienteNumero(hoy.getYear()), hoy, proveedor, request.solicitanteId());
        pedido.reemplazarLineas(lineas);
        pedido.setFechaEntregaPrevista(
                calcularFechaEntrega(request.fechaEntregaPrevista(), proveedor, request.lineas(), hoy));

        return mapper.toResponse(pedidoRepository.save(pedido));
    }

    @Transactional
    public PedidoCompraResponse actualizar(Long id, PedidoCompraRequest request) {
        PedidoCompra pedido = buscar(id);

        if (!pedido.esEditable()) {
            throw new ReglaNegocioException("Solo se puede modificar un pedido en estado BORRADOR; el pedido "
                    + pedido.getNumero() + " está en " + pedido.getEstado());
        }

        validarLineasSinDuplicados(request.lineas());
        Proveedor proveedor = buscarProveedorActivo(request.proveedorId());
        List<LineaPedidoCompra> lineas = construirLineas(proveedor, request.lineas());
        validarSolicitante(request.solicitanteId());

        pedido.setProveedor(proveedor);
        pedido.setSolicitanteId(request.solicitanteId());
        pedido.reemplazarLineas(lineas);
        pedido.setFechaEntregaPrevista(calcularFechaEntrega(
                request.fechaEntregaPrevista(), proveedor, request.lineas(), LocalDate.now(clock)));

        return mapper.toResponse(pedidoRepository.save(pedido));
    }

    // ------------------------------------------------------------------ reglas

    private void validarLineasSinDuplicados(List<LineaPedidoCompraRequest> lineas) {
        Set<Long> vistos = new HashSet<>();
        for (LineaPedidoCompraRequest linea : lineas) {
            if (!vistos.add(linea.productoId())) {
                throw new ReglaNegocioException("El producto " + linea.productoId()
                        + " aparece en más de una línea; agrupa las cantidades en una sola");
            }
        }
    }

    private Proveedor buscarProveedorActivo(Long proveedorId) {
        Proveedor proveedor = proveedorRepository.findById(proveedorId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el proveedor con id " + proveedorId));
        if (!proveedor.isActivo()) {
            throw new ReglaNegocioException("No se pueden hacer pedidos a un proveedor inactivo: "
                    + proveedor.getRazonSocial());
        }
        return proveedor;
    }

    /**
     * Regla: solo se pueden pedir productos del catálogo de ese proveedor.
     * El precio se copia del catálogo en este momento.
     */
    private List<LineaPedidoCompra> construirLineas(Proveedor proveedor, List<LineaPedidoCompraRequest> peticion) {
        Map<Long, ProductoProveedor> catalogo = catalogoPorProducto(proveedor);
        List<LineaPedidoCompra> lineas = new ArrayList<>();

        for (LineaPedidoCompraRequest linea : peticion) {
            ProductoProveedor enCatalogo = catalogo.get(linea.productoId());
            if (enCatalogo == null) {
                throw new ReglaNegocioException("El producto " + linea.productoId()
                        + " no está en el catálogo del proveedor " + proveedor.getRazonSocial());
            }
            lineas.add(new LineaPedidoCompra(linea.productoId(), linea.cantidad(), enCatalogo.getPrecioCompra()));
        }
        return lineas;
    }

    /** I5: el solicitante existe en RRHH, está activo y tiene rol COMPRAS o DIRECCION. */
    private void validarSolicitante(Long solicitanteId) {
        EmpleadoDTO empleado = rrhhClient.obtenerEmpleado(solicitanteId);
        if (empleado == null || empleado.id() == null) {
            throw new RecursoNoEncontradoException("No existe en RRHH el empleado con id " + solicitanteId);
        }
        if (!empleado.estaActivo()) {
            throw new ReglaNegocioException("El solicitante " + empleado.nombreCompleto() + " no está activo en RRHH");
        }
        String rol = empleado.rol() == null ? "" : empleado.rol().trim().toUpperCase();
        if (!ROLES_SOLICITANTE.contains(rol)) {
            throw new ReglaNegocioException("El solicitante " + empleado.nombreCompleto()
                    + " tiene rol " + (rol.isEmpty() ? "desconocido" : rol)
                    + "; solo pueden solicitar pedidos de compra los roles COMPRAS o DIRECCION");
        }
    }

    /**
     * Si el usuario no indica fecha, se estima con el mayor plazo de entrega
     * de los productos pedidos. Si la indica, no puede ser anterior a hoy.
     */
    private LocalDate calcularFechaEntrega(LocalDate indicada, Proveedor proveedor,
            List<LineaPedidoCompraRequest> lineas, LocalDate hoy) {
        if (indicada != null) {
            if (indicada.isBefore(hoy)) {
                throw new ReglaNegocioException("La fecha de entrega prevista no puede ser anterior a hoy");
            }
            return indicada;
        }
        Map<Long, ProductoProveedor> catalogo = catalogoPorProducto(proveedor);
        int plazoMaximo = lineas.stream()
                .map(linea -> catalogo.get(linea.productoId()))
                .mapToInt(ProductoProveedor::getPlazoEntregaDias)
                .max()
                .orElse(0);
        return hoy.plusDays(plazoMaximo);
    }

    /** PC-{año}-{0001}: siguiente número correlativo del año, sin huecos. */
    String siguienteNumero(int anio) {
        String prefijo = "PC-" + anio + "-";
        int siguiente = pedidoRepository.findTopByNumeroStartingWithOrderByNumeroDesc(prefijo)
                .map(ultimo -> Integer.parseInt(ultimo.getNumero().substring(prefijo.length())) + 1)
                .orElse(1);
        return prefijo + String.format("%04d", siguiente);
    }

    private Map<Long, ProductoProveedor> catalogoPorProducto(Proveedor proveedor) {
        return proveedor.getCatalogo().stream()
                .collect(Collectors.toMap(ProductoProveedor::getProductoId, Function.identity(), (a, b) -> a));
    }

    private PedidoCompra buscar(Long id) {
        return pedidoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el pedido de compra con id " + id));
    }
}
