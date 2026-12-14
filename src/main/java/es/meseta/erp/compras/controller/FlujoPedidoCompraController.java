package es.meseta.erp.compras.controller;

import es.meseta.erp.compras.dto.AprobacionRequest;
import es.meseta.erp.compras.dto.PedidoCompraResponse;
import es.meseta.erp.compras.dto.RecepcionRequest;
import es.meseta.erp.compras.dto.RechazoRequest;
import es.meseta.erp.compras.service.FlujoPedidoCompraService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Transiciones de estado de los pedidos de compra (paquete C).
 *
 * <p>Todas devuelven 200 con el pedido actualizado; 404 si el pedido no
 * existe y 409 si la transición no está permitida o no se cumple una regla
 * (umbral, rol del aprobador, cantidades de recepción).</p>
 */
@RestController
@RequestMapping("/api/pedidos-compra/{id}")
public class FlujoPedidoCompraController {

    private final FlujoPedidoCompraService flujoService;

    public FlujoPedidoCompraController(FlujoPedidoCompraService flujoService) {
        this.flujoService = flujoService;
    }

    @PostMapping("/solicitar-aprobacion")
    public PedidoCompraResponse solicitarAprobacion(@PathVariable Long id) {
        return flujoService.solicitarAprobacion(id);
    }

    @PostMapping("/aprobar")
    public PedidoCompraResponse aprobar(@PathVariable Long id, @Valid @RequestBody AprobacionRequest request) {
        return flujoService.aprobar(id, request.aprobadorId());
    }

    @PostMapping("/rechazar")
    public PedidoCompraResponse rechazar(@PathVariable Long id, @Valid @RequestBody RechazoRequest request) {
        return flujoService.rechazar(id, request.aprobadorId(), request.motivo());
    }

    @PostMapping("/enviar")
    public PedidoCompraResponse enviar(@PathVariable Long id) {
        return flujoService.enviar(id);
    }

    /** El cuerpo es opcional: sin cuerpo se recibe todo lo pendiente. */
    @PostMapping("/recibir")
    public PedidoCompraResponse recibir(@PathVariable Long id,
            @Valid @RequestBody(required = false) RecepcionRequest request) {
        return flujoService.recibir(id, request);
    }

    @PostMapping("/cancelar")
    public PedidoCompraResponse cancelar(@PathVariable Long id) {
        return flujoService.cancelar(id);
    }
}
