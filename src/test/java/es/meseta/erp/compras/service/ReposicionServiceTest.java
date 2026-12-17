package es.meseta.erp.compras.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import es.meseta.erp.compras.client.InventarioClient;
import es.meseta.erp.compras.client.dto.ProductoDTO;
import es.meseta.erp.compras.dto.PropuestaReposicionLineaResponse;
import es.meseta.erp.compras.exception.RecursoNoEncontradoException;
import es.meseta.erp.compras.exception.ServicioExternoNoDisponibleException;
import es.meseta.erp.compras.model.ProductoProveedor;
import es.meseta.erp.compras.model.Proveedor;
import es.meseta.erp.compras.repository.ProductoProveedorRepository;
import es.meseta.erp.compras.repository.ProveedorRepository;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Propuesta de reposición (I4): cantidad sugerida y proveedor preferente.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReposicionServiceTest {

    private static final ProductoDTO MONITOR = new ProductoDTO(2L, "MON-024", "Monitor 24\"", "", 1, 5, true);
    private static final ProductoDTO TONER = new ProductoDTO(6L, "TON-HP", "Tóner HP", "", 4, 6, true);

    @Mock
    private InventarioClient inventarioClient;

    @Mock
    private ProductoProveedorRepository productoProveedorRepository;

    @Mock
    private ProveedorRepository proveedorRepository;

    private ReposicionService service;
    private Proveedor distrinfo;
    private Proveedor tecnoimport;

    @BeforeEach
    void setUp() {
        service = new ReposicionService(inventarioClient, productoProveedorRepository, proveedorRepository);
        distrinfo = proveedor(1L, "Distrinfo Castilla");
        tecnoimport = proveedor(3L, "TecnoImport Iberia");

        when(proveedorRepository.existsById(1L)).thenReturn(true);
        when(proveedorRepository.existsById(3L)).thenReturn(true);
        when(inventarioClient.listarBajoMinimo()).thenReturn(List.of(MONITOR, TONER));
        // Orden del repositorio: preferente primero y después el más barato.
        when(productoProveedorRepository.buscarProveedoresActivosDeProducto(2L)).thenReturn(List.of(
                new ProductoProveedor(distrinfo, 2L, "DI-MON24", new BigDecimal("110.50"), 5, true),
                new ProductoProveedor(tecnoimport, 2L, "TI-M24", new BigDecimal("99.90"), 10, false)));
        when(productoProveedorRepository.buscarProveedoresActivosDeProducto(6L)).thenReturn(List.of());
    }

    @Test
    void laCantidadSugeridaEsDosVecesElMinimoMenosElStock() {
        assertEquals(9, ReposicionService.cantidadSugerida(MONITOR));  // 2×5 − 1
        assertEquals(8, ReposicionService.cantidadSugerida(TONER));    // 2×6 − 4
    }

    @Test
    void sugiereElProveedorPreferenteConSuPrecio() {
        List<PropuestaReposicionLineaResponse> propuesta = service.propuesta(null);

        PropuestaReposicionLineaResponse monitor = propuesta.get(0);
        assertEquals(2L, monitor.productoId().longValue());
        assertEquals(9, monitor.cantidadSugerida().intValue());
        assertEquals(1L, monitor.proveedorId().longValue());
        assertEquals("Distrinfo Castilla", monitor.proveedorNombre());
        assertTrue(monitor.preferente());
        assertEquals(new BigDecimal("994.50"), monitor.importe()); // 9 × 110.50
    }

    @Test
    void unProductoSinProveedorSeDevuelveSinProveedorParaAvisar() {
        PropuestaReposicionLineaResponse toner = service.propuesta(null).get(1);

        assertEquals(6L, toner.productoId().longValue());
        assertEquals(8, toner.cantidadSugerida().intValue());
        assertNull(toner.proveedorId());
        assertNull(toner.importe());
    }

    @Test
    void conProveedorSeUsaElPrecioDeEseProveedorYSeOmiteLoQueNoSuministra() {
        List<PropuestaReposicionLineaResponse> propuesta = service.propuesta(3L);

        assertEquals(1, propuesta.size());
        assertEquals(3L, propuesta.get(0).proveedorId().longValue());
        assertEquals(new BigDecimal("99.90"), propuesta.get(0).precioCompra());
    }

    @Test
    void seIgnoranLosProductosQueNoNecesitanReposicion() {
        ProductoDTO justo = new ProductoDTO(9L, "X", "X", "", 10, 5, true); // 2×5 − 10 = 0
        when(inventarioClient.listarBajoMinimo()).thenReturn(List.of(justo));

        assertTrue(service.propuesta(null).isEmpty());
    }

    @Test
    void proveedorInexistenteDevuelve404() {
        assertThrows(RecursoNoEncontradoException.class, () -> service.propuesta(42L));
    }

    @Test
    void siInventarioNoRespondeSePropagaEl503() {
        when(inventarioClient.listarBajoMinimo())
                .thenThrow(new ServicioExternoNoDisponibleException("Inventario", new RuntimeException()));

        assertThrows(ServicioExternoNoDisponibleException.class, () -> service.propuesta(null));
    }

    private Proveedor proveedor(Long id, String nombre) {
        Proveedor proveedor = new Proveedor("B" + id, nombre, "x@x.es", "900", "Calle", "30 días");
        ReflectionTestUtils.setField(proveedor, "id", id);
        return proveedor;
    }
}
