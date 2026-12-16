package es.meseta.erp.compras.client;

import es.meseta.erp.compras.client.dto.MovimientoDTO;
import es.meseta.erp.compras.client.dto.ProductoDTO;
import es.meseta.erp.compras.exception.RecursoNoEncontradoException;
import es.meseta.erp.compras.exception.ReglaNegocioException;
import es.meseta.erp.compras.exception.ServicioExternoNoDisponibleException;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Implementación REST real de Inventario (I4).
 *
 * <p>Contrato revisado contra el documento v1.0 de Inventario (2026-12-08):
 * {@code GET /api/productos/{id}} devuelve 200 con el producto o 404 si no
 * existe. Si Inventario no responde o devuelve un error inesperado, Compras
 * responde 503.</p>
 */
@Component
@Profile("!stub")
public class InventarioRestClient implements InventarioClient {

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

    /**
     * {@code POST /api/movimientos}: 201 si se registra, 404 si el producto no
     * existe y 409 si Inventario lo rechaza por una regla de negocio.
     */
    @Override
    public void registrarMovimiento(MovimientoDTO movimiento) {
        try {
            restClient.post()
                    .uri("/api/movimientos")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(movimiento)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 404) {
                throw new RecursoNoEncontradoException(
                        "Inventario no encuentra el producto " + movimiento.productoId());
            }
            if (ex.getStatusCode().value() == 400 || ex.getStatusCode().value() == 409) {
                throw new ReglaNegocioException("Inventario ha rechazado la " + movimiento.tipo()
                        + " del producto " + movimiento.productoId() + ": " + ex.getResponseBodyAsString());
            }
            throw new ServicioExternoNoDisponibleException("Inventario", ex);
        } catch (RestClientException ex) {
            throw new ServicioExternoNoDisponibleException("Inventario", ex);
        }
    }

    /**
     * I4 (paquete B): {@code GET /api/productos/bajo-minimo}.
     *
     * <p>Cualquier error de Inventario (incluido un 404 si el endpoint no
     * existiera) se trata como servicio no disponible: sin esa lista no se
     * puede calcular la propuesta.</p>
     */
    @Override
    public List<ProductoDTO> listarBajoMinimo() {
        try {
            ProductoDTO[] productos = restClient.get()
                    .uri("/api/productos/bajo-minimo")
                    .retrieve()
                    .body(ProductoDTO[].class);
            return productos == null ? List.of() : Arrays.asList(productos);
        } catch (RestClientException ex) {
            throw new ServicioExternoNoDisponibleException("Inventario", ex);
        }
    }
}
