package es.meseta.erp.compras.service;

import es.meseta.erp.compras.client.InventarioClient;
import es.meseta.erp.compras.client.dto.ProductoDTO;
import es.meseta.erp.compras.dto.CatalogoProductoResponse;
import es.meseta.erp.compras.dto.ProductoProveedorRequest;
import es.meseta.erp.compras.dto.ProductoProveedorResponse;
import es.meseta.erp.compras.exception.RecursoNoEncontradoException;
import es.meseta.erp.compras.exception.ReglaNegocioException;
import es.meseta.erp.compras.model.ProductoProveedor;
import es.meseta.erp.compras.model.Proveedor;
import es.meseta.erp.compras.repository.ProductoProveedorRepository;
import es.meseta.erp.compras.repository.ProveedorRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lógica de negocio del catálogo de proveedores.
 */
@Service
public class CatalogoService {

    private final ProveedorRepository proveedorRepository;
    private final ProductoProveedorRepository productoProveedorRepository;
    private final InventarioClient inventarioClient;
    private final CatalogoMapper mapper;

    public CatalogoService(ProveedorRepository proveedorRepository,
            ProductoProveedorRepository productoProveedorRepository,
            InventarioClient inventarioClient,
            CatalogoMapper mapper) {
        this.proveedorRepository = proveedorRepository;
        this.productoProveedorRepository = productoProveedorRepository;
        this.inventarioClient = inventarioClient;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<ProductoProveedorResponse> listarPorProveedor(Long proveedorId) {
        buscarProveedor(proveedorId);

        return productoProveedorRepository.findByProveedorId(proveedorId)
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional
    public ProductoProveedorResponse anadir(Long proveedorId, ProductoProveedorRequest request) {
        Proveedor proveedor = buscarProveedor(proveedorId);

        if (!proveedor.isActivo()) {
            throw new ReglaNegocioException(
                    "No se puede añadir catálogo a un proveedor inactivo: " + proveedorId);
        }

        validarRequest(request);
        validarProductoEnInventario(request.productoId());

        if (productoProveedorRepository.existsByProveedorIdAndProductoId(
                proveedorId, request.productoId())) {
            throw new ReglaNegocioException(
                    "El producto " + request.productoId() + " ya está en el catálogo del proveedor " + proveedorId);
        }

        ProductoProveedor producto = new ProductoProveedor(
                proveedor,
                request.productoId(),
                request.referenciaProveedor(),
                request.precioCompra(),
                request.plazoEntregaDias(),
                request.preferente());

        proveedor.agregarProducto(producto);

        return mapper.toResponse(productoProveedorRepository.save(producto));
    }

    @Transactional
    public ProductoProveedorResponse actualizar(Long id, ProductoProveedorRequest request) {
        ProductoProveedor producto = buscarProducto(id);
        Proveedor proveedor = producto.getProveedor();

        if (!proveedor.isActivo()) {
            throw new ReglaNegocioException(
                    "No se puede modificar el catálogo de un proveedor inactivo: " + proveedor.getId());
        }

        validarRequest(request);
        validarProductoEnInventario(request.productoId());

        if (productoProveedorRepository.existsByProveedorIdAndProductoIdAndIdNot(
                proveedor.getId(), request.productoId(), id)) {
            throw new ReglaNegocioException(
                    "El producto " + request.productoId() + " ya está en el catálogo del proveedor " + proveedor.getId());
        }

        producto.setProductoId(request.productoId());
        producto.setReferenciaProveedor(request.referenciaProveedor());
        producto.setPrecioCompra(request.precioCompra());
        producto.setPlazoEntregaDias(request.plazoEntregaDias());
        producto.setPreferente(request.preferente());

        return mapper.toResponse(productoProveedorRepository.save(producto));
    }

    @Transactional
    public void eliminar(Long id) {
        ProductoProveedor producto = buscarProducto(id);
        productoProveedorRepository.delete(producto);
    }

    /**
     * I8: proveedores activos que suministran un producto.
     */
    @Transactional(readOnly = true)
    public List<CatalogoProductoResponse> buscarPorProducto(Long productoId) {
        return productoProveedorRepository.buscarProveedoresActivosDeProducto(productoId)
                .stream()
                .map(mapper::toCatalogoProducto)
                .toList();
    }

    private Proveedor buscarProveedor(Long id) {
        return proveedorRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el proveedor con id " + id));
    }

    private ProductoProveedor buscarProducto(Long id) {
        return productoProveedorRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la línea de catálogo con id " + id));
    }

    private void validarProductoEnInventario(Long productoId) {
        ProductoDTO producto = inventarioClient.obtenerProducto(productoId);
        if (producto == null || producto.id() == null) {
            throw new RecursoNoEncontradoException("No existe el producto con id " + productoId);
        }
        if (!producto.activo()) {
            throw new ReglaNegocioException("El producto " + productoId + " no está activo en Inventario");
        }
    }

    private void validarRequest(ProductoProveedorRequest request) {
        if (request.referenciaProveedor() == null || request.referenciaProveedor().isBlank()) {
            throw new ReglaNegocioException("La referencia del proveedor es obligatoria");
        }
        if (request.precioCompra() == null
                || request.precioCompra().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ReglaNegocioException("El precio de compra debe ser mayor que 0");
        }
        if (request.plazoEntregaDias() == null || request.plazoEntregaDias() < 0) {
            throw new ReglaNegocioException("El plazo de entrega no puede ser negativo");
        }
    }
}
