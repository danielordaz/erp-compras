package es.meseta.erp.compras.service;

import es.meseta.erp.compras.dto.LineaPedidoCompraResponse;
import es.meseta.erp.compras.dto.PedidoCompraResponse;
import es.meseta.erp.compras.model.LineaPedidoCompra;
import es.meseta.erp.compras.model.PedidoCompra;
import es.meseta.erp.compras.model.ProductoProveedor;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Convierte pedidos de compra en DTOs de la API.
 *
 * <p>Debe llamarse dentro de una transacción: lee las líneas y el catálogo
 * del proveedor, que se cargan de forma perezosa.</p>
 */
@Component
public class PedidoCompraMapper {

    private final PoliticaAprobacion politica;

    @Autowired
    public PedidoCompraMapper(PoliticaAprobacion politica) {
        this.politica = politica;
    }

    /** Mapper con el umbral por defecto (3.000 €), para tests unitarios. */
    public PedidoCompraMapper() {
        this(PoliticaAprobacion.porDefecto());
    }

    public PedidoCompraResponse toResponse(PedidoCompra pedido) {
        Map<Long, String> referencias = pedido.getProveedor().getCatalogo().stream()
                .collect(Collectors.toMap(
                        ProductoProveedor::getProductoId,
                        ProductoProveedor::getReferenciaProveedor,
                        (a, b) -> a));

        return new PedidoCompraResponse(
                pedido.getId(),
                pedido.getNumero(),
                pedido.getFecha(),
                pedido.getFechaEntregaPrevista(),
                pedido.getProveedor().getId(),
                pedido.getProveedor().getRazonSocial(),
                pedido.getSolicitanteId(),
                pedido.getAprobadorId(),
                pedido.getEstado(),
                pedido.getTotal(),
                pedido.getFechaRecepcion(),
                pedido.getMotivoRechazo(),
                politica.requiereDireccion(pedido.getTotal()),
                pedido.getLineas().stream()
                        .map(linea -> toLineaResponse(linea, referencias::get))
                        .toList()
        );
    }

    private LineaPedidoCompraResponse toLineaResponse(LineaPedidoCompra linea,
            Function<Long, String> referenciaDe) {
        return new LineaPedidoCompraResponse(
                linea.getId(),
                linea.getProductoId(),
                referenciaDe.apply(linea.getProductoId()),
                linea.getCantidad(),
                linea.getCantidadRecibida(),
                linea.getPrecioUnitario(),
                linea.getImporte()
        );
    }
}
