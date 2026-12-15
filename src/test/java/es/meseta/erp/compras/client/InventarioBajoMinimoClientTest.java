package es.meseta.erp.compras.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import es.meseta.erp.compras.client.dto.ProductoDTO;
import es.meseta.erp.compras.exception.ServicioExternoNoDisponibleException;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * I4 (paquete B): {@code GET /api/productos/bajo-minimo} de Inventario.
 */
class InventarioBajoMinimoClientTest {

    private static final String BAJO_MINIMO_JSON = """
            [
              {"id": 2, "sku": "MON-024", "nombre": "Monitor 24 pulgadas", "descripcion": "Monitor Full HD",
               "categoriaId": 2, "precioCoste": 95.00, "precioVenta": 149.90, "iva": 21,
               "stockActual": 1, "stockMinimo": 5, "activo": true, "bajoMinimo": true}
            ]
            """;

    private HttpServer server;

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void mapeaLaListaDeProductosBajoMinimo() throws IOException {
        InventarioRestClient client = clienteQueResponde(200, BAJO_MINIMO_JSON);

        List<ProductoDTO> productos = client.listarBajoMinimo();

        assertEquals(1, productos.size());
        assertEquals("MON-024", productos.get(0).sku());
        assertEquals(1, productos.get(0).stockActual().intValue());
        assertEquals(5, productos.get(0).stockMinimo().intValue());
    }

    @Test
    void listaVaciaSiNoHayProductosBajoMinimo() throws IOException {
        assertEquals(0, clienteQueResponde(200, "[]").listarBajoMinimo().size());
    }

    @Test
    void errorDeInventarioSeTraduceA503() throws IOException {
        InventarioRestClient client = clienteQueResponde(500, "{}");

        assertThrows(ServicioExternoNoDisponibleException.class, client::listarBajoMinimo);
    }

    @Test
    void inventarioCaidoSeTraduceA503() {
        InventarioRestClient client = new InventarioRestClient(new RestClientFactory(), "http://127.0.0.1:1");

        assertThrows(ServicioExternoNoDisponibleException.class, client::listarBajoMinimo);
    }

    private InventarioRestClient clienteQueResponde(int status, String json) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/productos/bajo-minimo", exchange -> responder(exchange, status, json));
        server.start();
        return new InventarioRestClient(new RestClientFactory(),
                "http://127.0.0.1:" + server.getAddress().getPort());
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
