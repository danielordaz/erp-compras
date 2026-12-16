package es.meseta.erp.compras.client;

import es.meseta.erp.compras.client.dto.EmpleadoDTO;
import es.meseta.erp.compras.exception.RecursoNoEncontradoException;
import es.meseta.erp.compras.exception.ServicioExternoNoDisponibleException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Implementación REST real de RRHH (I5): {@code GET /api/empleados/{id}}.
 *
 * <p>200 devuelve el empleado; 404 se traduce a {@link RecursoNoEncontradoException}
 * con un mensaje comprensible; timeout, conexión rechazada o cualquier otro
 * error se traduce a {@link ServicioExternoNoDisponibleException} (503).</p>
 */
@Component
@Profile("!stub")
public class RrhhRestClient implements RrhhClient {

    private final RestClient restClient;

    public RrhhRestClient(RestClientFactory factory,
            @Value("${rrhh.service.url}") String baseUrl) {
        this.restClient = factory.crear(baseUrl);
    }

    @Override
    public EmpleadoDTO obtenerEmpleado(Long id) {
        try {
            return restClient.get()
                    .uri("/api/empleados/{id}", id)
                    .retrieve()
                    .body(EmpleadoDTO.class);
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 404) {
                throw new RecursoNoEncontradoException("No existe en RRHH el empleado con id " + id);
            }
            throw new ServicioExternoNoDisponibleException("RRHH", ex);
        } catch (RestClientException ex) {
            throw new ServicioExternoNoDisponibleException("RRHH", ex);
        }
    }
}
