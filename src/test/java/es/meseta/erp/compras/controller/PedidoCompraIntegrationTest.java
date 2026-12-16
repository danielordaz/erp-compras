package es.meseta.erp.compras.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import es.meseta.erp.compras.dto.LineaPedidoCompraRequest;
import es.meseta.erp.compras.dto.PedidoCompraRequest;
import es.meseta.erp.compras.dto.PedidoCompraResponse;
import es.meseta.erp.compras.dto.ProductoProveedorRequest;
import es.meseta.erp.compras.dto.PropuestaReposicionLineaResponse;
import es.meseta.erp.compras.dto.ProveedorRequest;
import es.meseta.erp.compras.dto.ProveedorResponse;
import es.meseta.erp.compras.model.EstadoPedidoCompra;
import es.meseta.erp.compras.repository.PedidoCompraRepository;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;

/**
 * Paquete B de punta a punta sobre la API, con H2 y los stubs de Inventario
 * y RRHH (perfil {@code stub}).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("stub")
class PedidoCompraIntegrationTest {

    private static final long ELENA_COMPRAS = 5L;
    private static final long LUCIA_COMERCIAL = 2L;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PedidoCompraRepository pedidoRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Test
    void creaConsultaYEditaUnPedidoEnBorrador() throws Exception {
        ProveedorResponse proveedor = proveedorConCatalogo();

        MvcResult creado = mockMvc.perform(post("/api/pedidos-compra")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(pedido(proveedor.id(), ELENA_COMPRAS, linea(2L, 3), linea(6L, 2)))))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.estado").value("BORRADOR"))
                .andExpect(jsonPath("$.lineas.length()").value(2))
                .andReturn();

        PedidoCompraResponse pedido = leer(creado, PedidoCompraResponse.class);
        assertTrue(pedido.numero().matches("PC-\\d{4}-\\d{4}"), pedido.numero());
        // 3 × 110.50 + 2 × 45.00
        assertEquals(new BigDecimal("421.50"), pedido.total());

        mockMvc.perform(get("/api/pedidos-compra/{id}", pedido.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numero").value(pedido.numero()))
                .andExpect(jsonPath("$.lineas[0].referenciaProveedor").value("REF-2"));

        mockMvc.perform(get("/api/pedidos-compra")
                        .param("proveedorId", proveedor.id().toString())
                        .param("estado", "BORRADOR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(put("/api/pedidos-compra/{id}", pedido.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(pedido(proveedor.id(), ELENA_COMPRAS, linea(2L, 1)))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numero").value(pedido.numero()))
                .andExpect(jsonPath("$.lineas.length()").value(1))
                .andExpect(jsonPath("$.total").value(110.50));
    }

    @Test
    void losNumerosSonCorrelativos() throws Exception {
        ProveedorResponse proveedor = proveedorConCatalogo();

        PedidoCompraResponse primero = crear(pedido(proveedor.id(), ELENA_COMPRAS, linea(2L, 1)));
        PedidoCompraResponse segundo = crear(pedido(proveedor.id(), ELENA_COMPRAS, linea(2L, 1)));

        int n1 = Integer.parseInt(primero.numero().substring(8));
        int n2 = Integer.parseInt(segundo.numero().substring(8));
        assertEquals(n1 + 1, n2);
    }

    @Test
    void solicitanteSinRolDeComprasDevuelve409() throws Exception {
        ProveedorResponse proveedor = proveedorConCatalogo();

        mockMvc.perform(post("/api/pedidos-compra")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(pedido(proveedor.id(), LUCIA_COMERCIAL, linea(2L, 1)))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.path").value("/api/pedidos-compra"));
    }

    @Test
    void solicitanteInexistenteDevuelve404() throws Exception {
        ProveedorResponse proveedor = proveedorConCatalogo();

        mockMvc.perform(post("/api/pedidos-compra")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(pedido(proveedor.id(), 999L, linea(2L, 1)))))
                .andExpect(status().isNotFound());
    }

    @Test
    void productoFueraDelCatalogoDevuelve409() throws Exception {
        ProveedorResponse proveedor = proveedorConCatalogo();

        mockMvc.perform(post("/api/pedidos-compra")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(pedido(proveedor.id(), ELENA_COMPRAS, linea(5L, 10)))))
                .andExpect(status().isConflict());
    }

    @Test
    void pedidoSinLineasOCantidadCeroDevuelve400() throws Exception {
        ProveedorResponse proveedor = proveedorConCatalogo();

        mockMvc.perform(post("/api/pedidos-compra")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new PedidoCompraRequest(proveedor.id(), ELENA_COMPRAS, null, List.of()))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/pedidos-compra")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(pedido(proveedor.id(), ELENA_COMPRAS, linea(2L, 0)))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void noSeEditaUnPedidoQueNoEstaEnBorrador() throws Exception {
        ProveedorResponse proveedor = proveedorConCatalogo();
        PedidoCompraResponse pedido = crear(pedido(proveedor.id(), ELENA_COMPRAS, linea(2L, 1)));

        // Simula que el paquete C ya lo ha enviado a aprobación.
        transactionTemplate.executeWithoutResult(tx -> pedidoRepository.findById(pedido.id())
                .orElseThrow()
                .setEstado(EstadoPedidoCompra.PENDIENTE_APROBACION));

        mockMvc.perform(put("/api/pedidos-compra/{id}", pedido.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(pedido(proveedor.id(), ELENA_COMPRAS, linea(2L, 5)))))
                .andExpect(status().isConflict());
    }

    @Test
    void estadoNoValidoEnElFiltroDevuelve400() throws Exception {
        mockMvc.perform(get("/api/pedidos-compra").param("estado", "INVENTADO"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void pedidoInexistenteDevuelve404() throws Exception {
        mockMvc.perform(get("/api/pedidos-compra/{id}", 999_999))
                .andExpect(status().isNotFound());
    }

    @Test
    void propuestaDeReposicionParaUnProveedor() throws Exception {
        ProveedorResponse proveedor = proveedorConCatalogo();

        // Stub de Inventario: MON-024 (1 de 5) y TON-HP (4 de 6) bajo mínimo.
        MvcResult result = mockMvc.perform(get("/api/reposicion/propuesta")
                        .param("proveedorId", proveedor.id().toString()))
                .andExpect(status().isOk())
                .andReturn();

        PropuestaReposicionLineaResponse[] propuesta = leer(result, PropuestaReposicionLineaResponse[].class);
        assertEquals(2, propuesta.length);

        PropuestaReposicionLineaResponse monitor = propuesta[0];
        assertEquals("MON-024", monitor.sku());
        assertEquals(9, monitor.cantidadSugerida().intValue());   // 2×5 − 1
        assertEquals(proveedor.id(), monitor.proveedorId());
        assertEquals(new BigDecimal("994.50"), monitor.importe());

        assertEquals(8, propuesta[1].cantidadSugerida().intValue()); // 2×6 − 4
    }

    @Test
    void propuestaConProveedorInexistenteDevuelve404() throws Exception {
        mockMvc.perform(get("/api/reposicion/propuesta").param("proveedorId", "999999"))
                .andExpect(status().isNotFound());
    }

    // ---------------------------------------------------------------- ayudas

    /** Proveedor nuevo con MON-024 (110.50 €, 5 días) y TON-HP (45.00 €, 3 días). */
    private ProveedorResponse proveedorConCatalogo() throws Exception {
        String cif = String.format("B%08d", Math.abs(System.nanoTime() % 100_000_000L));
        MvcResult result = mockMvc.perform(post("/api/proveedores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new ProveedorRequest(cif, "Proveedor B " + cif,
                                "b@example.com", "983000000", "Calle Mayor 1", "30 días"))))
                .andExpect(status().isCreated())
                .andReturn();
        ProveedorResponse proveedor = leer(result, ProveedorResponse.class);

        anadirAlCatalogo(proveedor.id(), new ProductoProveedorRequest(
                2L, "REF-2", new BigDecimal("110.50"), 5, true));
        anadirAlCatalogo(proveedor.id(), new ProductoProveedorRequest(
                6L, "REF-6", new BigDecimal("45.00"), 3, false));
        return proveedor;
    }

    private void anadirAlCatalogo(Long proveedorId, ProductoProveedorRequest linea) throws Exception {
        mockMvc.perform(post("/api/proveedores/{id}/catalogo", proveedorId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(linea)))
                .andExpect(status().isCreated());
    }

    private PedidoCompraResponse crear(PedidoCompraRequest request) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/pedidos-compra")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(request)))
                .andExpect(status().isCreated())
                .andReturn();
        return leer(result, PedidoCompraResponse.class);
    }

    private PedidoCompraRequest pedido(Long proveedorId, Long solicitanteId, LineaPedidoCompraRequest... lineas) {
        return new PedidoCompraRequest(proveedorId, solicitanteId, null, List.of(lineas));
    }

    private LineaPedidoCompraRequest linea(Long productoId, int cantidad) {
        return new LineaPedidoCompraRequest(productoId, cantidad);
    }

    private String json(Object valor) throws Exception {
        return objectMapper.writeValueAsString(valor);
    }

    private <T> T leer(MvcResult result, Class<T> tipo) throws Exception {
        return objectMapper.readValue(result.getResponse().getContentAsString(), tipo);
    }
}
