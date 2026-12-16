package es.meseta.erp.compras.controller;

import es.meseta.erp.compras.dto.CatalogoProductoResponse;
import es.meseta.erp.compras.dto.ProductoProveedorRequest;
import es.meseta.erp.compras.dto.ProductoProveedorResponse;
import es.meseta.erp.compras.service.CatalogoService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * API REST del catálogo de proveedores.
 */
@RestController
@RequestMapping("/api")
public class CatalogoController {

    private final CatalogoService catalogoService;

    public CatalogoController(CatalogoService catalogoService) {
        this.catalogoService = catalogoService;
    }

    @GetMapping("/proveedores/{proveedorId}/catalogo")
    public List<ProductoProveedorResponse> listar(@PathVariable Long proveedorId) {
        return catalogoService.listarPorProveedor(proveedorId);
    }

    @PostMapping("/proveedores/{proveedorId}/catalogo")
    public ResponseEntity<ProductoProveedorResponse> anadir(
            @PathVariable Long proveedorId,
            @Valid @RequestBody ProductoProveedorRequest request) {

        ProductoProveedorResponse creado = catalogoService.anadir(proveedorId, request);
        return ResponseEntity
                .created(URI.create("/api/catalogo/" + creado.id()))
                .body(creado);
    }

    @GetMapping("/catalogo")
    public List<CatalogoProductoResponse> buscarPorProducto(@RequestParam Long productoId) {
        return catalogoService.buscarPorProducto(productoId);
    }

    @PutMapping("/catalogo/{id}")
    public ProductoProveedorResponse actualizar(
            @PathVariable Long id,
            @Valid @RequestBody ProductoProveedorRequest request) {
        return catalogoService.actualizar(id, request);
    }

    @DeleteMapping("/catalogo/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        catalogoService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
