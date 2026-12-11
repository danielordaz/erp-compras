package es.meseta.erp.compras.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import es.meseta.erp.compras.client.dto.EmpleadoDTO;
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
 * Verifica el cliente REST de RRHH (I5) con un servidor HTTP local.
 */
class RrhhRestClientTest {

    /** Incluye campos que Compras no usa: deben ignorarse. */
    private static final String EMPLEADO_JSON = """
            {
              "id": 5,
              "dni": "12345678Z",
              "nombre": "Elena",
              "apellidos": "Ruiz Pastor",
              "email": "elena.ruiz@meseta.es",
              "rol": "COMPRAS",
              "departamentoId": 5,
              "departamentoNombre": "Compras",
              "salarioBrutoAnual": 26000.00,
              "activo": true
            }
            """;

    private HttpServer server;
    private RrhhRestClient client;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/empleados/5", exchange -> responder(exchange, 200, EMPLEADO_JSON));
        server.createContext("/api/empleados/99", exchange -> responder(exchange, 404,
                "{\"status\":404,\"message\":\"No existe el empleado 99\"}"));
        server.createContext("/api/empleados/500", exchange -> responder(exchange, 500, "{}"));
        server.start();

        client = new RrhhRestClient(new RestClientFactory(),
                "http://127.0.0.1:" + server.getAddress().getPort());
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    void deserializaElEmpleado() {
        EmpleadoDTO empleado = client.obtenerEmpleado(5L);

        assertEquals(5L, empleado.id().longValue());
        assertEquals("COMPRAS", empleado.rol());
        assertEquals("Elena Ruiz Pastor", empleado.nombreCompleto());
        assertTrue(empleado.estaActivo());
    }

    @Test
    void un404SeTraduceARecursoNoEncontrado() {
        assertThrows(RecursoNoEncontradoException.class, () -> client.obtenerEmpleado(99L));
    }

    @Test
    void un500SeTraduceA503() {
        assertThrows(ServicioExternoNoDisponibleException.class, () -> client.obtenerEmpleado(500L));
    }

    @Test
    void servicioCaidoSeTraduceA503() {
        // Puerto 1: conexión rechazada, como si rrhh-service estuviera parado.
        RrhhRestClient sinServicio = new RrhhRestClient(new RestClientFactory(), "http://127.0.0.1:1");

        assertThrows(ServicioExternoNoDisponibleException.class, () -> sinServicio.obtenerEmpleado(5L));
    }

    private static void responder(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
