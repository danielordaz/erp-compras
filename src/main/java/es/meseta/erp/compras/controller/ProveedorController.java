package es.meseta.erp.compras.controller;

import es.meseta.erp.compras.dto.ProveedorRequest;
import es.meseta.erp.compras.dto.ProveedorResponse;
import es.meseta.erp.compras.service.ProveedorService;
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
 * API REST de proveedores.
 */
@RestController
@RequestMapping("/api/proveedores")
public class ProveedorController {

    private final ProveedorService proveedorService;

    public ProveedorController(ProveedorService proveedorService) {
        this.proveedorService = proveedorService;
    }

    @GetMapping
    public List<ProveedorResponse> listar(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Boolean activo) {
        return proveedorService.listar(q, activo);
    }

    @GetMapping("/{id}")
    public ProveedorResponse obtener(@PathVariable Long id) {
        return proveedorService.obtener(id);
    }

    @PostMapping
    public ResponseEntity<ProveedorResponse> crear(@Valid @RequestBody ProveedorRequest request) {
        ProveedorResponse creado = proveedorService.crear(request);
        return ResponseEntity
                .created(URI.create("/api/proveedores/" + creado.id()))
                .body(creado);
    }

    @PutMapping("/{id}")
    public ProveedorResponse actualizar(
            @PathVariable Long id,
            @Valid @RequestBody ProveedorRequest request) {
        return proveedorService.actualizar(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> darDeBaja(@PathVariable Long id) {
        proveedorService.darDeBaja(id);
        return ResponseEntity.noContent().build();
    }
}
