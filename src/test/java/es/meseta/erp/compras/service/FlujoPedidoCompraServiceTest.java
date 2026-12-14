package es.meseta.erp.compras.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import es.meseta.erp.compras.client.InventarioClient;
import es.meseta.erp.compras.client.RrhhClient;
import es.meseta.erp.compras.client.dto.EmpleadoDTO;
import es.meseta.erp.compras.dto.PedidoCompraResponse;
import es.meseta.erp.compras.exception.RecursoNoEncontradoException;
import es.meseta.erp.compras.exception.ReglaNegocioException;
import es.meseta.erp.compras.exception.ServicioExternoNoDisponibleException;
import es.meseta.erp.compras.model.EstadoPedidoCompra;
import es.meseta.erp.compras.model.LineaPedidoCompra;
import es.meseta.erp.compras.model.PedidoCompra;
import es.meseta.erp.compras.model.ProductoProveedor;
import es.meseta.erp.compras.model.Proveedor;
import es.meseta.erp.compras.repository.PedidoCompraRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

/**
 * Reglas del flujo de aprobación (paquete C), sin base de datos.
 * La recepción con Inventario se prueba en {@code FlujoPedidoCompraIntegrationTest}.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FlujoPedidoCompraServiceTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 14);
    private static final long MARTA_DIRECCION = 1L;
    private static final long LUCIA_COMERCIAL = 2L;
    private static final long ELENA_COMPRAS = 5L;
    private static final long INACTIVO = 7L;

    @Mock
    private PedidoCompraRepository pedidoRepository;

    @Mock
    private RrhhClient rrhhClient;

    @Mock
    private InventarioClient inventarioClient;

    private FlujoPedidoCompraService service;
    private Proveedor proveedor;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(HOY.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        service = new FlujoPedidoCompraService(pedidoRepository, rrhhClient, inventarioClient,
                PoliticaAprobacion.porDefecto(), new PedidoCompraMapper(), null, clock);

        proveedor = new Proveedor("B47000001", "Distrinfo Castilla", "pedidos@distrinfo.es",
                "983000001", "Valladolid", "30 días");
        proveedor.agregarProducto(new ProductoProveedor(proveedor, 2L, "DI-MON24",
                new BigDecimal("110.50"), 5, true));

        when(rrhhClient.obtenerEmpleado(MARTA_DIRECCION))
                .thenReturn(new EmpleadoDTO(1L, "Marta", "Gil Herrero", "DIRECCION", true));
        when(rrhhClient.obtenerEmpleado(LUCIA_COMERCIAL))
                .thenReturn(new EmpleadoDTO(2L, "Lucía", "Pardo Martín", "COMERCIAL", true));
        when(rrhhClient.obtenerEmpleado(ELENA_COMPRAS))
                .thenReturn(new EmpleadoDTO(5L, "Elena", "Ruiz Pastor", "compras ", true));
        when(rrhhClient.obtenerEmpleado(INACTIVO))
                .thenReturn(new EmpleadoDTO(7L, "Rosa", "Antiguo", "DIRECCION", false));
    }

    @Test
    void solicitarAprobacionPasaAPendienteYLimpiaElRechazoAnterior() {
        PedidoCompra pedido = pedido(EstadoPedidoCompra.BORRADOR, 3);
        pedido.setMotivoRechazo("Marta Gil Herrero: revisa el precio");

        PedidoCompraResponse respuesta = service.solicitarAprobacion(1L);

        assertEquals(EstadoPedidoCompra.PENDIENTE_APROBACION, respuesta.estado());
        assertNull(respuesta.motivoRechazo());
    }

    @Test
    void comprasApruebaHastaElUmbral() {
        pedido(EstadoPedidoCompra.PENDIENTE_APROBACION, 9); // 994,50 €

        PedidoCompraResponse respuesta = service.aprobar(1L, ELENA_COMPRAS);

        assertEquals(EstadoPedidoCompra.APROBADO, respuesta.estado());
        assertEquals(ELENA_COMPRAS, respuesta.aprobadorId());
    }

    @Test
    void porEncimaDelUmbralComprasNoPuedeAprobar() {
        PedidoCompra pedido = pedido(EstadoPedidoCompra.PENDIENTE_APROBACION, 30); // 3.315,00 €

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> service.aprobar(1L, ELENA_COMPRAS));

        assertTrue(ex.getMessage().contains("solo los aprueba DIRECCION"), ex.getMessage());
        assertEquals(EstadoPedidoCompra.PENDIENTE_APROBACION, pedido.getEstado());
        assertNull(pedido.getAprobadorId());
    }

    @Test
    void porEncimaDelUmbralApruebaDireccion() {
        pedido(EstadoPedidoCompra.PENDIENTE_APROBACION, 30);

        PedidoCompraResponse respuesta = service.aprobar(1L, MARTA_DIRECCION);

        assertEquals(EstadoPedidoCompra.APROBADO, respuesta.estado());
        assertTrue(respuesta.requiereDireccion());
    }

    @Test
    void unComercialNoApruebaNiSiquieraPedidosPequenos() {
        pedido(EstadoPedidoCompra.PENDIENTE_APROBACION, 1);

        assertThrows(ReglaNegocioException.class, () -> service.aprobar(1L, LUCIA_COMERCIAL));
    }

    @Test
    void aprobadorInactivoOInexistente() {
        pedido(EstadoPedidoCompra.PENDIENTE_APROBACION, 1);
        when(rrhhClient.obtenerEmpleado(999L))
                .thenThrow(new RecursoNoEncontradoException("No existe en RRHH el empleado con id 999"));

        assertThrows(ReglaNegocioException.class, () -> service.aprobar(1L, INACTIVO));
        assertThrows(RecursoNoEncontradoException.class, () -> service.aprobar(1L, 999L));
    }

    @Test
    void siRrhhNoRespondeNoSeApruebaNada() {
        PedidoCompra pedido = pedido(EstadoPedidoCompra.PENDIENTE_APROBACION, 1);
        when(rrhhClient.obtenerEmpleado(ELENA_COMPRAS))
                .thenThrow(new ServicioExternoNoDisponibleException("RRHH", new RuntimeException("timeout")));

        assertThrows(ServicioExternoNoDisponibleException.class, () -> service.aprobar(1L, ELENA_COMPRAS));
        assertEquals(EstadoPedidoCompra.PENDIENTE_APROBACION, pedido.getEstado());
    }

    @Test
    void noSeApruebaUnPedidoQueNoEstaPendiente() {
        pedido(EstadoPedidoCompra.BORRADOR, 1);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> service.aprobar(1L, MARTA_DIRECCION));

        assertTrue(ex.getMessage().contains("BORRADOR"), ex.getMessage());
        verify(rrhhClient, never()).obtenerEmpleado(any());
    }

    @Test
    void rechazarVuelveABorradorConMotivo() {
        PedidoCompra pedido = pedido(EstadoPedidoCompra.PENDIENTE_APROBACION, 30);

        PedidoCompraResponse respuesta = service.rechazar(1L, MARTA_DIRECCION, "  Pide otro presupuesto ");

        assertEquals(EstadoPedidoCompra.BORRADOR, respuesta.estado());
        assertEquals("Marta Gil Herrero: Pide otro presupuesto", respuesta.motivoRechazo());
        assertNull(pedido.getAprobadorId());
        assertTrue(pedido.esEditable());
    }

    @Test
    void enviarYCancelar() {
        pedido(EstadoPedidoCompra.APROBADO, 1);
        assertEquals(EstadoPedidoCompra.ENVIADO, service.enviar(1L).estado());

        // Un pedido ya enviado no se puede cancelar.
        assertThrows(ReglaNegocioException.class, () -> service.cancelar(1L));
    }

    @Test
    void pedidoInexistente() {
        when(pedidoRepository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> service.enviar(404L));
    }

    private PedidoCompra pedido(EstadoPedidoCompra estado, int monitores) {
        PedidoCompra pedido = new PedidoCompra("PC-2026-0001", HOY, proveedor, ELENA_COMPRAS);
        pedido.agregarLinea(new LineaPedidoCompra(2L, monitores, new BigDecimal("110.50")));
        pedido.setEstado(estado);
        when(pedidoRepository.findById(1L)).thenReturn(Optional.of(pedido));
        return pedido;
    }
}
