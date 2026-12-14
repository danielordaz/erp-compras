package es.meseta.erp.compras.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import es.meseta.erp.compras.client.InventarioStubClient;
import es.meseta.erp.compras.client.dto.MovimientoDTO;
import es.meseta.erp.compras.dto.AprobacionRequest;
import es.meseta.erp.compras.dto.LineaPedidoCompraRequest;
import es.meseta.erp.compras.dto.LineaRecepcionRequest;
import es.meseta.erp.compras.dto.PedidoCompraRequest;
import es.meseta.erp.compras.dto.PedidoCompraResponse;
import es.meseta.erp.compras.dto.ProductoProveedorRequest;
import es.meseta.erp.compras.dto.ProveedorRequest;
import es.meseta.erp.compras.dto.ProveedorResponse;
import es.meseta.erp.compras.dto.RecepcionRequest;
import es.meseta.erp.compras.dto.RechazoRequest;
import es.meseta.erp.compras.exception.ServicioExternoNoDisponibleException;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.ObjectMapper;

/**
 * Paquete C de punta a punta: aprobación con umbral (I5) y recepción con
 * ENTRADAS en Inventario (I4), con H2 y los stubs (perfil {@code stub}).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("stub")
class FlujoPedidoCompraIntegrationTest {

    private static final long MARTA_DIRECCION = 1L;
    private static final long LUCIA_COMERCIAL = 2L;
    private static final long ELENA_COMPRAS = 5L;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoSpyBean
    private InventarioStubClient inventario;

    @AfterEach
    void restaurarInventario() {
        doCallRealMethod().when(inventario).registrarMovimiento(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void flujoCompletoHastaRecibirGeneraUnaEntradaPorLinea() throws Exception {
        PedidoCompraResponse pedido = crearPedido(linea(2L, 9), linea(6L, 4)); // 994,50 + 180,00

        accion(pedido, "solicitar-aprobacion", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("PENDIENTE_APROBACION"));
        accion(pedido, "aprobar", new AprobacionRequest(ELENA_COMPRAS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("APROBADO"))
                .andExpect(jsonPath("$.aprobadorId").value(ELENA_COMPRAS))
                .andExpect(jsonPath("$.requiereDireccion").value(false));
        accion(pedido, "enviar", null)
                .andExpect(jsonPath("$.estado").value("ENVIADO"));
        accion(pedido, "recibir", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("RECIBIDO"))
                .andExpect(jsonPath("$.fechaRecepcion").exists())
                .andExpect(jsonPath("$.lineas[0].cantidadRecibida").value(9))
                .andExpect(jsonPath("$.lineas[1].cantidadRecibida").value(4));

        List<MovimientoDTO> entradas = inventario.movimientosDe(pedido.numero());
        assertEquals(2, entradas.size());
        assertEquals(new MovimientoDTO(2L, "ENTRADA", 9, pedido.numero(),
                "Recepción del pedido de compra " + pedido.numero()), entradas.get(0));
        assertEquals(6L, entradas.get(1).productoId());
    }

    @Test
    void recepcionParcialMantieneElPedidoEnviado() throws Exception {
        PedidoCompraResponse pedido = pedidoEnviado(linea(2L, 9), linea(6L, 4));
        Long monitores = pedido.lineas().get(0).id();
        Long toner = pedido.lineas().get(1).id();

        accion(pedido, "recibir", new RecepcionRequest(List.of(
                new LineaRecepcionRequest(monitores, 5), new LineaRecepcionRequest(toner, 0))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ENVIADO"))
                .andExpect(jsonPath("$.lineas[0].cantidadRecibida").value(5));

        // No se puede recibir más de lo pendiente (quedan 4 monitores).
        accion(pedido, "recibir", new RecepcionRequest(List.of(new LineaRecepcionRequest(monitores, 5))))
                .andExpect(status().isConflict());

        // Sin cuerpo se recibe el resto.
        accion(pedido, "recibir", null)
                .andExpect(jsonPath("$.estado").value("RECIBIDO"));

        List<MovimientoDTO> entradas = inventario.movimientosDe(pedido.numero());
        assertEquals(List.of(5, 4, 4), entradas.stream().map(MovimientoDTO::cantidad).toList());
    }

    @Test
    void siInventarioCaeAMitadAlReintentarNoSeDuplicanEntradas() throws Exception {
        PedidoCompraResponse pedido = pedidoEnviado(linea(2L, 9), linea(6L, 4));
        doThrow(new ServicioExternoNoDisponibleException("Inventario", new RuntimeException("caído")))
                .when(inventario).registrarMovimiento(argThat(m -> m != null && m.productoId() == 6L));

        accion(pedido, "recibir", null)
                .andExpect(status().isServiceUnavailable());
        assertEquals(1, inventario.movimientosDe(pedido.numero()).size());

        restaurarInventario();
        accion(pedido, "recibir", null)
                .andExpect(jsonPath("$.estado").value("RECIBIDO"))
                .andExpect(jsonPath("$.lineas[0].cantidadRecibida").value(9));

        List<MovimientoDTO> entradas = inventario.movimientosDe(pedido.numero());
        assertEquals(List.of(2L, 6L), entradas.stream().map(MovimientoDTO::productoId).toList());
    }

    @Test
    void porEncimaDelUmbralSoloApruebaDireccion() throws Exception {
        PedidoCompraResponse pedido = crearPedido(linea(2L, 30)); // 3.315,00 €
        accion(pedido, "solicitar-aprobacion", null)
                .andExpect(jsonPath("$.requiereDireccion").value(true));

        accion(pedido, "aprobar", new AprobacionRequest(ELENA_COMPRAS))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("DIRECCION")));

        accion(pedido, "aprobar", new AprobacionRequest(MARTA_DIRECCION))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("APROBADO"));
    }

    @Test
    void rechazarDevuelveABorradorYSePuedeEditar() throws Exception {
        PedidoCompraResponse pedido = crearPedido(linea(2L, 2));
        accion(pedido, "solicitar-aprobacion", null);

        accion(pedido, "rechazar", new RechazoRequest(MARTA_DIRECCION, "Solo hacen falta 1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("BORRADOR"))
                .andExpect(jsonPath("$.motivoRechazo").value("Marta Gil Herrero: Solo hacen falta 1"));

        mockMvc.perform(put("/api/pedidos-compra/{id}", pedido.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(pedidoRequest(pedido.proveedorId(), linea(2L, 1)))))
                .andExpect(status().isOk());
    }

    @Test
    void erroresDeValidacionYTransiciones() throws Exception {
        PedidoCompraResponse pedido = crearPedido(linea(2L, 1));

        // Aprobar sin pasar por pendiente, recibir sin enviar.
        accion(pedido, "aprobar", new AprobacionRequest(MARTA_DIRECCION)).andExpect(status().isConflict());
        accion(pedido, "recibir", null).andExpect(status().isConflict());

        accion(pedido, "solicitar-aprobacion", null);
        accion(pedido, "aprobar", new AprobacionRequest(LUCIA_COMERCIAL)).andExpect(status().isConflict());
        accion(pedido, "aprobar", new AprobacionRequest(999L)).andExpect(status().isNotFound());
        accion(pedido, "rechazar", new RechazoRequest(MARTA_DIRECCION, " ")).andExpect(status().isBadRequest());
        accion(pedido, "aprobar", null).andExpect(status().isBadRequest());

        // Un pedido pendiente no se cancela; uno en borrador sí.
        accion(pedido, "cancelar", null).andExpect(status().isConflict());
        PedidoCompraResponse otro = crearPedido(linea(2L, 1));
        accion(otro, "cancelar", null).andExpect(jsonPath("$.estado").value("CANCELADO"));
        accion(otro, "solicitar-aprobacion", null).andExpect(status().isConflict());

        mockMvc.perform(post("/api/pedidos-compra/{id}/enviar", 999_999))
                .andExpect(status().isNotFound());
    }

    // ---------------------------------------------------------------- ayudas

    private ResultActions accion(PedidoCompraResponse pedido, String accion, Object cuerpo) throws Exception {
        var peticion = post("/api/pedidos-compra/{id}/" + accion, pedido.id());
        if (cuerpo != null) {
            peticion.contentType(MediaType.APPLICATION_JSON).content(json(cuerpo));
        }
        return mockMvc.perform(peticion);
    }

    private PedidoCompraResponse pedidoEnviado(LineaPedidoCompraRequest... lineas) throws Exception {
        PedidoCompraResponse pedido = crearPedido(lineas);
        accion(pedido, "solicitar-aprobacion", null).andExpect(status().isOk());
        accion(pedido, "aprobar", new AprobacionRequest(MARTA_DIRECCION)).andExpect(status().isOk());
        MvcResult enviado = accion(pedido, "enviar", null).andExpect(status().isOk()).andReturn();
        return leer(enviado, PedidoCompraResponse.class);
    }

    /** Pedido de Elena (COMPRAS) a un proveedor nuevo con MON-024 (110,50 €) y TON-HP (45,00 €). */
    private PedidoCompraResponse crearPedido(LineaPedidoCompraRequest... lineas) throws Exception {
        ProveedorResponse proveedor = proveedorConCatalogo();
        MvcResult result = mockMvc.perform(post("/api/pedidos-compra")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(pedidoRequest(proveedor.id(), lineas))))
                .andExpect(status().isCreated())
                .andReturn();
        return leer(result, PedidoCompraResponse.class);
    }

    private ProveedorResponse proveedorConCatalogo() throws Exception {
        String cif = String.format("C%08d", Math.abs(System.nanoTime() % 100_000_000L));
        MvcResult result = mockMvc.perform(post("/api/proveedores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new ProveedorRequest(cif, "Proveedor C " + cif,
                                "c@example.com", "983000000", "Calle Mayor 1", "30 días"))))
                .andExpect(status().isCreated())
                .andReturn();
        ProveedorResponse proveedor = leer(result, ProveedorResponse.class);

        for (ProductoProveedorRequest linea : List.of(
                new ProductoProveedorRequest(2L, "REF-2", new BigDecimal("110.50"), 5, true),
                new ProductoProveedorRequest(6L, "REF-6", new BigDecimal("45.00"), 3, false))) {
            mockMvc.perform(post("/api/proveedores/{id}/catalogo", proveedor.id())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(linea)))
                    .andExpect(status().isCreated());
        }
        return proveedor;
    }

    private PedidoCompraRequest pedidoRequest(Long proveedorId, LineaPedidoCompraRequest... lineas) {
        return new PedidoCompraRequest(proveedorId, ELENA_COMPRAS, null, List.of(lineas));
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
