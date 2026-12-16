package es.meseta.erp.compras.service;

import es.meseta.erp.compras.client.InventarioClient;
import es.meseta.erp.compras.client.dto.ProductoDTO;
import es.meseta.erp.compras.dto.PropuestaReposicionLineaResponse;
import es.meseta.erp.compras.exception.RecursoNoEncontradoException;
import es.meseta.erp.compras.model.ProductoProveedor;
import es.meseta.erp.compras.repository.ProductoProveedorRepository;
import es.meseta.erp.compras.repository.ProveedorRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Propuesta de reposición (paquete B, integración I4).
 *
 * <p>Pide a Inventario los productos bajo mínimo y, para cada uno, sugiere
 * {@code 2 × stockMinimo − stockActual} unidades del proveedor preferente
 * (si hay varios o ninguno preferente, el de menor precio de compra).</p>
 *
 * <p>Con {@code proveedorId} la propuesta se limita a los productos bajo mínimo
 * que ese proveedor suministra, a su precio: así el formulario puede cargar
 * la propuesta para el proveedor que ya ha elegido el usuario.</p>
 */
@Service
public class ReposicionService {

    private final InventarioClient inventarioClient;
    private final ProductoProveedorRepository productoProveedorRepository;
    private final ProveedorRepository proveedorRepository;

    public ReposicionService(InventarioClient inventarioClient,
            ProductoProveedorRepository productoProveedorRepository,
            ProveedorRepository proveedorRepository) {
        this.inventarioClient = inventarioClient;
        this.productoProveedorRepository = productoProveedorRepository;
        this.proveedorRepository = proveedorRepository;
    }

    @Transactional(readOnly = true)
    public List<PropuestaReposicionLineaResponse> propuesta(Long proveedorId) {
        if (proveedorId != null && !proveedorRepository.existsById(proveedorId)) {
            throw new RecursoNoEncontradoException("No existe el proveedor con id " + proveedorId);
        }

        List<PropuestaReposicionLineaResponse> lineas = new ArrayList<>();

        for (ProductoDTO producto : inventarioClient.listarBajoMinimo()) {
            int cantidad = cantidadSugerida(producto);
            if (cantidad <= 0) {
                continue;
            }

            // Ordenados por preferente desc y precio asc (consulta del paquete A).
            List<ProductoProveedor> candidatos =
                    productoProveedorRepository.buscarProveedoresActivosDeProducto(producto.id());

            Optional<ProductoProveedor> elegido = proveedorId == null
                    ? candidatos.stream().findFirst()
                    : candidatos.stream()
                            .filter(pp -> pp.getProveedor().getId().equals(proveedorId))
                            .findFirst();

            if (elegido.isEmpty() && proveedorId != null) {
                continue; // ese proveedor no lo suministra
            }

            lineas.add(toLinea(producto, cantidad, elegido.orElse(null)));
        }
        return lineas;
    }

    /** Regla del enunciado: 2 × stockMinimo − stockActual. */
    static int cantidadSugerida(ProductoDTO producto) {
        int minimo = producto.stockMinimo() == null ? 0 : producto.stockMinimo();
        int actual = producto.stockActual() == null ? 0 : producto.stockActual();
        return 2 * minimo - actual;
    }

    private PropuestaReposicionLineaResponse toLinea(ProductoDTO producto, int cantidad, ProductoProveedor pp) {
        if (pp == null) {
            return new PropuestaReposicionLineaResponse(
                    producto.id(), producto.sku(), producto.nombre(),
                    producto.stockActual(), producto.stockMinimo(), cantidad,
                    null, null, null, null, null, false, null);
        }
        BigDecimal importe = pp.getPrecioCompra()
                .multiply(BigDecimal.valueOf(cantidad))
                .setScale(2, RoundingMode.HALF_UP);

        return new PropuestaReposicionLineaResponse(
                producto.id(), producto.sku(), producto.nombre(),
                producto.stockActual(), producto.stockMinimo(), cantidad,
                pp.getProveedor().getId(), pp.getProveedor().getRazonSocial(),
                pp.getReferenciaProveedor(), pp.getPrecioCompra(), pp.getPlazoEntregaDias(),
                pp.isPreferente(), importe);
    }
}
