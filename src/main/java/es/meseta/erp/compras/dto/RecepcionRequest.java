package es.meseta.erp.compras.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Petición de recepción de mercancía (paquete C).
 *
 * <p>El cuerpo es opcional: sin cuerpo, o con {@code lineas} vacío, se recibe
 * todo lo pendiente del pedido. Con líneas se admite una recepción parcial;
 * el pedido sigue en ENVIADO hasta que se recibe todo.</p>
 */
public record RecepcionRequest(
        List<@Valid @NotNull LineaRecepcionRequest> lineas
) {

    public boolean esCompleta() {
        return lineas == null || lineas.isEmpty();
    }
}
