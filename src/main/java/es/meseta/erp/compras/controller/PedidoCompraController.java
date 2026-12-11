package es.meseta.erp.compras.controller;

import es.meseta.erp.compras.dto.PedidoCompraRequest;
import es.meseta.erp.compras.dto.PedidoCompraResponse;
import es.meseta.erp.compras.model.EstadoPedidoCompra;
import es.meseta.erp.compras.service.PedidoCompraService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * API REST de pedidos de compra (paquete B: alta, edición y consulta).
 *
 * <p>Las transiciones de estado ({@code /solicitar-aprobacion}, {@code /aprobar},
 * {@code /rechazar}, {@code /enviar}, {@code /recibir}, {@code /cancelar})
 * las añade el paquete C sobre este mismo recurso.</p>
 */
@RestController
@RequestMapping("/api/pedidos-compra")
public class PedidoCompraController {

    private final PedidoCompraService pedidoService;

    public PedidoCompraController(PedidoCompraService pedidoService) {
        this.pedidoService = pedidoService;
    }

    @GetMapping
    public List<PedidoCompraResponse> listar(
            @RequestParam(required = false) EstadoPedidoCompra estado,
            @RequestParam(required = false) Long proveedorId) {
        return pedidoService.listar(estado, proveedorId);
    }

    @GetMapping("/{id}")
    public PedidoCompraResponse obtener(@PathVariable Long id) {
        return pedidoService.obtener(id);
    }

    @PostMapping
    public ResponseEntity<PedidoCompraResponse> crear(@Valid @RequestBody PedidoCompraRequest request) {
        PedidoCompraResponse creado = pedidoService.crear(request);
        return ResponseEntity
                .created(URI.create("/api/pedidos-compra/" + creado.id()))
                .body(creado);
    }

    @PutMapping("/{id}")
    public PedidoCompraResponse actualizar(
            @PathVariable Long id,
            @Valid @RequestBody PedidoCompraRequest request) {
        return pedidoService.actualizar(id, request);
    }
}
