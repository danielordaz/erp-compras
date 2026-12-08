package es.meseta.erp.compras.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import es.meseta.erp.compras.client.dto.ProductoDTO;
import es.meseta.erp.compras.exception.RecursoNoEncontradoException;
import es.meseta.erp.compras.exception.ServicioExternoNoDisponibleException;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Verifica el cliente REST de Inventario contra el JSON del contrato v1.0.
 */
class InventarioRestClientTest {

    private static final String PRODUCTO_JSON = """
            {
              "id": 2,
              "sku": "MON-024",
              "nombre": "Monitor 24 pulgadas",
              "descripcion": "Monitor Full HD",
              "categoriaId": 2,
              "categoriaNombre": "Perifericos",
              "precioCoste": 95.00,
              "precioVenta": 149.90,
              "iva": 21,
              "stockActual": 6,
              "stockMinimo": 5,
              "ubicacion": "A-02",
              "activo": true,
              "bajoMinimo": false
            }
            """;

    private static final String ERROR_404_JSON = """
            {"timestamp":"2026-12-08T10:00:00","status":404,"error":"Not Found","message":"No existe el producto con id 99","path":"/api/productos/99"}
            """;

    private HttpServer server;
    private InventarioRestClient client;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/productos/2", exchange -> responder(exchange, 200, PRODUCTO_JSON));
        server.createContext("/api/productos/99", exchange -> responder(exchange, 404, ERROR_404_JSON));
        server.createContext("/api/productos/500", exchange -> responder(exchange, 500, "{}"));
        server.start();

        String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
        client = new InventarioRestClient(new RestClientFactory(), baseUrl);
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    void mapeaElProductoDelContratoV1() {
        ProductoDTO producto = client.obtenerProducto(2L);

        assertEquals(2L, producto.id().longValue());
        assertEquals("MON-024", producto.sku());
        assertEquals("Monitor 24 pulgadas", producto.nombre());
        assertEquals(6, producto.stockActual().intValue());
        assertEquals(5, producto.stockMinimo().intValue());
        assertTrue(producto.activo());
    }

    @Test
    void traduceEl404DelContrato() {
        RecursoNoEncontradoException ex = assertThrows(
                RecursoNoEncontradoException.class,
                () -> client.obtenerProducto(99L));

        assertTrue(ex.getMessage().contains("99"));
    }

    @Test
    void traduceUnErrorInesperadoA503() {
        assertThrows(
                ServicioExternoNoDisponibleException.class,
                () -> client.obtenerProducto(500L));
    }

    private static void responder(HttpExchange exchange, int status, String json) throws IOException {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, body.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(body);
        }
    }
}
