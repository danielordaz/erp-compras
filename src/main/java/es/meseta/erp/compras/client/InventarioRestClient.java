package es.meseta.erp.compras.client;

import es.meseta.erp.compras.client.dto.ProductoDTO;
import es.meseta.erp.compras.exception.RecursoNoEncontradoException;
import es.meseta.erp.compras.exception.ReglaNegocioException;
import es.meseta.erp.compras.exception.ServicioExternoNoDisponibleException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Implementación REST real de Inventario (I4).
 *
 * <p><strong>CONTRATO PROVISIONAL.</strong> Los endpoints son los del
 * enunciado, pero los nombres exactos de los campos JSON deben revisarse en
 * <strong>A4b</strong> contra el {@code openapi.yaml} real de Inventario.</p>
 */
@Component
@Profile("!stub")
public class InventarioRestClient implements InventarioClient {

    // TODO(A4b): revisar nombres de campos y mapping contra el openapi.yaml real de Inventario.
    private final RestClient restClient;

    public InventarioRestClient(RestClientFactory factory,
            @Value("${inventario.service.url}") String baseUrl) {
        this.restClient = factory.crear(baseUrl);
    }

    @Override
    public ProductoDTO obtenerProducto(Long id) {
        try {
            return restClient.get()
                    .uri("/api/productos/{id}", id)
                    .retrieve()
                    .body(ProductoDTO.class);
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 404) {
                throw new RecursoNoEncontradoException("No existe el producto con id " + id);
            }
            if (ex.getStatusCode().value() == 409) {
                throw new ReglaNegocioException(
                        "Inventario ha rechazado el producto " + id + ": " + ex.getResponseBodyAsString());
            }
            throw new ServicioExternoNoDisponibleException("Inventario", ex);
        } catch (ResourceAccessException ex) {
            throw new ServicioExternoNoDisponibleException("Inventario", ex);
        } catch (RestClientException ex) {
            throw new ServicioExternoNoDisponibleException("Inventario", ex);
        }
    }
}
