package es.meseta.erp.compras.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import es.meseta.erp.compras.client.dto.MovimientoDTO;
import es.meseta.erp.compras.exception.ReglaNegocioException;
import es.meseta.erp.compras.exception.ServicioExternoNoDisponibleException;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * POST /api/movimientos de Inventario (I4): ENTRADA al recibir un pedido (paquete C).
 */
class InventarioMovimientosRestClientTest {

    private HttpServer server;
    private InventarioRestClient client;
    private final AtomicReference<String> cuerpoRecibido = new AtomicReference<>();
    private final AtomicReference<Integer> estadoRespuesta = new AtomicReference<>(201);

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/movimientos", exchange -> {
            cuerpoRecibido.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] body = "{\"id\":1}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(estadoRespuesta.get(), body.length);
            try (OutputStream output = exchange.getResponseBody()) {
                output.write(body);
            }
        });
        server.start();
        client = new InventarioRestClient(new RestClientFactory(),
                "http://127.0.0.1:" + server.getAddress().getPort());
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    void enviaLaEntradaConLaReferenciaDelPedido() {
        client.registrarMovimiento(MovimientoDTO.entrada(2L, 9, "PC-2026-0007", "Recepción"));

        String json = cuerpoRecibido.get();
        assertTrue(json.contains("\"tipo\":\"ENTRADA\""), json);
        assertTrue(json.contains("\"referenciaExterna\":\"PC-2026-0007\""), json);
        assertTrue(json.contains("\"cantidad\":9"), json);
        assertTrue(json.contains("\"productoId\":2"), json);
    }

    @Test
    void unRechazoDeInventarioEs409() {
        estadoRespuesta.set(409);

        assertThrows(ReglaNegocioException.class,
                () -> client.registrarMovimiento(MovimientoDTO.entrada(2L, 1, "PC-2026-0007", null)));
    }

    @Test
    void inventarioCaidoEs503() {
        server.stop(0);

        ServicioExternoNoDisponibleException ex = assertThrows(ServicioExternoNoDisponibleException.class,
                () -> client.registrarMovimiento(MovimientoDTO.entrada(2L, 1, "PC-2026-0007", null)));
        assertEquals(true, ex.getMessage().contains("Inventario"));
    }
}
