package es.meseta.erp.compras.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import es.meseta.erp.compras.client.RrhhClient;
import es.meseta.erp.compras.client.dto.EmpleadoDTO;
import es.meseta.erp.compras.dto.LineaPedidoCompraRequest;
import es.meseta.erp.compras.dto.PedidoCompraRequest;
import es.meseta.erp.compras.dto.PedidoCompraResponse;
import es.meseta.erp.compras.exception.RecursoNoEncontradoException;
import es.meseta.erp.compras.exception.ReglaNegocioException;
import es.meseta.erp.compras.exception.ServicioExternoNoDisponibleException;
import es.meseta.erp.compras.model.EstadoPedidoCompra;
import es.meseta.erp.compras.model.PedidoCompra;
import es.meseta.erp.compras.model.ProductoProveedor;
import es.meseta.erp.compras.model.Proveedor;
import es.meseta.erp.compras.repository.PedidoCompraRepository;
import es.meseta.erp.compras.repository.ProveedorRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

/**
 * Reglas de negocio del paquete B (pedidos de compra), sin base de datos.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PedidoCompraServiceTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 10);
    private static final Long PROVEEDOR_ID = 1L;
    private static final Long ELENA_COMPRAS = 5L;

    @Mock
    private PedidoCompraRepository pedidoRepository;

    @Mock
    private ProveedorRepository proveedorRepository;

    @Mock
    private RrhhClient rrhhClient;

    private PedidoCompraService service;
    private Proveedor proveedor;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(HOY.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        service = new PedidoCompraService(
                pedidoRepository, proveedorRepository, rrhhClient, new PedidoCompraMapper(), clock);

        proveedor = new Proveedor("B47000001", "Distrinfo Castilla", "pedidos@distrinfo.es",
                "983000001", "Valladolid", "30 días");
        proveedor.agregarProducto(new ProductoProveedor(proveedor, 2L, "DI-MON24",
                new BigDecimal("110.50"), 5, true));
        proveedor.agregarProducto(new ProductoProveedor(proveedor, 4L, "DI-RAT05",
                new BigDecimal("4.99"), 2, false));

        when(proveedorRepository.findById(PROVEEDOR_ID)).thenReturn(Optional.of(proveedor));
        when(rrhhClient.obtenerEmpleado(ELENA_COMPRAS))
                .thenReturn(new EmpleadoDTO(5L, "Elena", "Ruiz Pastor", "COMPRAS", true));
        when(pedidoRepository.findTopByNumeroStartingWithOrderByNumeroDesc("PC-2026-"))
                .thenReturn(Optional.empty());
        when(pedidoRepository.save(any(PedidoCompra.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void creaPedidoEnBorradorConPrecioDelCatalogoYTotal() {
        PedidoCompraResponse pedido = service.crear(request(
                linea(2L, 3), linea(4L, 2)));

        assertEquals(EstadoPedidoCompra.BORRADOR, pedido.estado());
        assertEquals("PC-2026-0001", pedido.numero());
        assertEquals(HOY, pedido.fecha());
        assertEquals("Distrinfo Castilla", pedido.proveedorNombre());
        // 3 × 110.50 + 2 × 4.99 = 331.50 + 9.98
        assertEquals(new BigDecimal("341.48"), pedido.total());
        assertEquals(new BigDecimal("110.50"), pedido.lineas().get(0).precioUnitario());
        assertEquals(new BigDecimal("331.50"), pedido.lineas().get(0).importe());
        assertEquals("DI-MON24", pedido.lineas().get(0).referenciaProveedor());
        assertEquals(0, pedido.lineas().get(0).cantidadRecibida().intValue());
    }

    @Test
    void elTotalSeRedondeaHalfUpADosDecimales() {
        proveedor.getCatalogo().get(1).setPrecioCompra(new BigDecimal("0.125"));

        PedidoCompraResponse pedido = service.crear(request(linea(4L, 1)));

        assertEquals(new BigDecimal("0.13"), pedido.total());
    }

    @Test
    void laFechaDeEntregaSeEstimaConElMayorPlazo() {
        PedidoCompraResponse pedido = service.crear(request(linea(2L, 1), linea(4L, 1)));

        assertEquals(HOY.plusDays(5), pedido.fechaEntregaPrevista());
    }

    @Test
    void laFechaDeEntregaNoPuedeSerAnteriorAHoy() {
        PedidoCompraRequest request = new PedidoCompraRequest(
                PROVEEDOR_ID, ELENA_COMPRAS, HOY.minusDays(1), List.of(linea(2L, 1)));

        assertThrows(ReglaNegocioException.class, () -> service.crear(request));
    }

    @Test
    void laNumeracionEsCorrelativaDentroDelAnio() {
        PedidoCompra ultimo = new PedidoCompra("PC-2026-0007", HOY, proveedor, ELENA_COMPRAS);
        when(pedidoRepository.findTopByNumeroStartingWithOrderByNumeroDesc("PC-2026-"))
                .thenReturn(Optional.of(ultimo));

        assertEquals("PC-2026-0008", service.crear(request(linea(2L, 1))).numero());
    }

    @Test
    void soloSePuedenPedirProductosDelCatalogoDelProveedor() {
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> service.crear(request(linea(5L, 10))));

        assertTrue(ex.getMessage().contains("no está en el catálogo"));
        verify(pedidoRepository, never()).save(any());
    }

    @Test
    void unProductoNoPuedeRepetirseEnDosLineas() {
        assertThrows(ReglaNegocioException.class,
                () -> service.crear(request(linea(2L, 1), linea(2L, 4))));
    }

    @Test
    void noSePuedePedirAUnProveedorInactivo() {
        proveedor.darDeBaja();

        assertThrows(ReglaNegocioException.class, () -> service.crear(request(linea(2L, 1))));
    }

    @Test
    void proveedorInexistenteDevuelve404() {
        PedidoCompraRequest request = new PedidoCompraRequest(99L, ELENA_COMPRAS, null, List.of(linea(2L, 1)));

        assertThrows(RecursoNoEncontradoException.class, () -> service.crear(request));
    }

    @Test
    void elSolicitanteDebeTenerRolComprasODireccion() {
        when(rrhhClient.obtenerEmpleado(2L))
                .thenReturn(new EmpleadoDTO(2L, "Lucía", "Pardo Martín", "COMERCIAL", true));
        PedidoCompraRequest request = new PedidoCompraRequest(PROVEEDOR_ID, 2L, null, List.of(linea(2L, 1)));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> service.crear(request));
        assertTrue(ex.getMessage().contains("COMERCIAL"));
    }

    @Test
    void direccionTambienPuedeSolicitar() {
        when(rrhhClient.obtenerEmpleado(1L))
                .thenReturn(new EmpleadoDTO(1L, "Marta", "Gil Herrero", "DIRECCION", true));
        PedidoCompraRequest request = new PedidoCompraRequest(PROVEEDOR_ID, 1L, null, List.of(linea(2L, 1)));

        assertEquals(1L, service.crear(request).solicitanteId().longValue());
    }

    @Test
    void elSolicitanteDebeEstarActivo() {
        when(rrhhClient.obtenerEmpleado(ELENA_COMPRAS))
                .thenReturn(new EmpleadoDTO(5L, "Elena", "Ruiz Pastor", "COMPRAS", false));

        assertThrows(ReglaNegocioException.class, () -> service.crear(request(linea(2L, 1))));
    }

    @Test
    void solicitanteInexistenteEnRrhhDevuelve404() {
        when(rrhhClient.obtenerEmpleado(ELENA_COMPRAS))
                .thenThrow(new RecursoNoEncontradoException("No existe en RRHH el empleado con id 5"));

        assertThrows(RecursoNoEncontradoException.class, () -> service.crear(request(linea(2L, 1))));
    }

    @Test
    void siRrhhNoRespondeSePropagaEl503() {
        when(rrhhClient.obtenerEmpleado(ELENA_COMPRAS))
                .thenThrow(new ServicioExternoNoDisponibleException("RRHH", new RuntimeException("timeout")));

        assertThrows(ServicioExternoNoDisponibleException.class, () -> service.crear(request(linea(2L, 1))));
        verify(pedidoRepository, never()).save(any());
    }

    @Test
    void editarEnBorradorRecalculaLineasYTotal() {
        PedidoCompra existente = new PedidoCompra("PC-2026-0003", HOY, proveedor, ELENA_COMPRAS);
        when(pedidoRepository.findById(3L)).thenReturn(Optional.of(existente));

        PedidoCompraResponse editado = service.actualizar(3L, request(linea(4L, 10)));

        assertEquals("PC-2026-0003", editado.numero());
        assertEquals(1, editado.lineas().size());
        assertEquals(new BigDecimal("49.90"), editado.total());
    }

    @Test
    void soloSeEditaEnBorrador() {
        PedidoCompra aprobado = new PedidoCompra("PC-2026-0004", HOY, proveedor, ELENA_COMPRAS);
        aprobado.setEstado(EstadoPedidoCompra.APROBADO);
        when(pedidoRepository.findById(4L)).thenReturn(Optional.of(aprobado));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> service.actualizar(4L, request(linea(2L, 1))));
        assertTrue(ex.getMessage().contains("BORRADOR"));
    }

    private PedidoCompraRequest request(LineaPedidoCompraRequest... lineas) {
        return new PedidoCompraRequest(PROVEEDOR_ID, ELENA_COMPRAS, null, List.of(lineas));
    }

    private LineaPedidoCompraRequest linea(Long productoId, int cantidad) {
        return new LineaPedidoCompraRequest(productoId, cantidad);
    }
}
