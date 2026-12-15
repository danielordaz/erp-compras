package es.meseta.erp.compras.client;

import es.meseta.erp.compras.client.dto.MovimientoDTO;
import es.meseta.erp.compras.client.dto.ProductoDTO;
import es.meseta.erp.compras.exception.RecursoNoEncontradoException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Implementación falsa de Inventario para desarrollo y demo (I4).
 *
 * <p>Se activa con el perfil {@code stub}, que es el modo por defecto del
 * compose del módulo. Devuelve los productos semilla del enunciado con los
 * mismos campos que el contrato real. En integración se sustituye por
 * {@link InventarioRestClient} al usar cualquier perfil distinto de
 * {@code stub}.</p>
 */
@Component
@Profile("stub")
public class InventarioStubClient implements InventarioClient {

    private static final Logger log = LoggerFactory.getLogger(InventarioStubClient.class);

    private final List<MovimientoDTO> movimientos = new CopyOnWriteArrayList<>();

    private static final Map<Long, ProductoDTO> PRODUCTOS = Map.of(
            1L, new ProductoDTO(1L, "PORT-001", "Portátil 15\"",
                    "Portátil 15\"", 12, 5, true),
            2L, new ProductoDTO(2L, "MON-024", "Monitor 24\"",
                    "Monitor 24\"", 6, 5, true),
            3L, new ProductoDTO(3L, "TEC-010", "Teclado",
                    "Teclado", 40, 10, true),
            4L, new ProductoDTO(4L, "RAT-005", "Ratón inalámbrico",
                    "Ratón inalámbrico", 35, 10, true),
            5L, new ProductoDTO(5L, "PAP-A4", "Folios A4 500 h.",
                    "Folios A4 500 h.", 200, 50, true),
            6L, new ProductoDTO(6L, "TON-HP", "Tóner HP",
                    "Tóner HP", 8, 6, true)
    );

    /**
     * Situación simulada para la propuesta de reposición (paquete B).
     *
     * <p>Con los datos semilla ningún producto está bajo mínimo, así que el stub
     * simula el estado del escenario E2E después de vender 5 monitores
     * (MON-024: 6 - 5 = 1) y un tóner con poco stock (TON-HP: 4 de 6).</p>
     */
    private static final List<ProductoDTO> BAJO_MINIMO = List.of(
            new ProductoDTO(2L, "MON-024", "Monitor 24\"",
                    "Monitor 24\"", 1, 5, true),
            new ProductoDTO(6L, "TON-HP", "Tóner HP",
                    "Tóner HP", 4, 6, true)
    );

    @Override
    public List<ProductoDTO> listarBajoMinimo() {
        return BAJO_MINIMO;
    }

    @Override
    public ProductoDTO obtenerProducto(Long id) {
        ProductoDTO producto = PRODUCTOS.get(id);
        if (producto == null) {
            throw new RecursoNoEncontradoException("No existe el producto con id " + id);
        }
        return producto;
    }

    /**
     * Guarda el movimiento en memoria (no cambia el stock de los productos
     * semilla) para poder comprobar en la demo y en los tests qué ENTRADAS
     * se habrían enviado a Inventario.
     */
    @Override
    public void registrarMovimiento(MovimientoDTO movimiento) {
        obtenerProducto(movimiento.productoId());
        movimientos.add(movimiento);
        log.info("[stub Inventario] {} de {} uds. del producto {} (ref. {})",
                movimiento.tipo(), movimiento.cantidad(), movimiento.productoId(), movimiento.referenciaExterna());
    }

    /** Movimientos registrados desde que arrancó la aplicación. */
    public List<MovimientoDTO> getMovimientos() {
        return List.copyOf(movimientos);
    }

    public List<MovimientoDTO> movimientosDe(String referenciaExterna) {
        return movimientos.stream()
                .filter(m -> referenciaExterna.equals(m.referenciaExterna()))
                .toList();
    }
}
