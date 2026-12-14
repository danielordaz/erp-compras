package es.meseta.erp.compras.model;

import static es.meseta.erp.compras.model.EstadoPedidoCompra.APROBADO;
import static es.meseta.erp.compras.model.EstadoPedidoCompra.BORRADOR;
import static es.meseta.erp.compras.model.EstadoPedidoCompra.CANCELADO;
import static es.meseta.erp.compras.model.EstadoPedidoCompra.ENVIADO;
import static es.meseta.erp.compras.model.EstadoPedidoCompra.PENDIENTE_APROBACION;
import static es.meseta.erp.compras.model.EstadoPedidoCompra.RECIBIDO;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/**
 * Tabla de transiciones del pedido de compra (paquete C).
 */
class EstadoPedidoCompraTest {

    @Test
    void caminoFeliz() {
        assertTrue(BORRADOR.puedePasarA(PENDIENTE_APROBACION));
        assertTrue(PENDIENTE_APROBACION.puedePasarA(APROBADO));
        assertTrue(APROBADO.puedePasarA(ENVIADO));
        assertTrue(ENVIADO.puedePasarA(RECIBIDO));
    }

    @Test
    void rechazarDevuelveABorrador() {
        assertTrue(PENDIENTE_APROBACION.puedePasarA(BORRADOR));
    }

    @Test
    void soloSeCancelaDesdeBorradorOAprobado() {
        assertTrue(BORRADOR.puedePasarA(CANCELADO));
        assertTrue(APROBADO.puedePasarA(CANCELADO));
        assertFalse(PENDIENTE_APROBACION.puedePasarA(CANCELADO));
        assertFalse(ENVIADO.puedePasarA(CANCELADO));
    }

    @Test
    void noSeSaltanPasos() {
        assertFalse(BORRADOR.puedePasarA(APROBADO));
        assertFalse(APROBADO.puedePasarA(RECIBIDO));
        assertFalse(BORRADOR.puedePasarA(ENVIADO));
    }

    @Test
    void recibidoYCanceladoSonFinales() {
        assertTrue(RECIBIDO.esFinal());
        assertTrue(CANCELADO.esFinal());
        assertFalse(ENVIADO.esFinal());
        for (EstadoPedidoCompra destino : EstadoPedidoCompra.values()) {
            assertFalse(RECIBIDO.puedePasarA(destino));
            assertFalse(CANCELADO.puedePasarA(destino));
        }
    }

    @Test
    void laLineaNoAdmiteRecibirMasDeLoPendiente() {
        LineaPedidoCompra linea = new LineaPedidoCompra(2L, 5, new BigDecimal("10.00"));

        linea.registrarRecepcion(3);
        assertFalse(linea.estaCompleta());
        assertThrows(IllegalArgumentException.class, () -> linea.registrarRecepcion(3));
        assertThrows(IllegalArgumentException.class, () -> linea.registrarRecepcion(0));

        linea.registrarRecepcion(2);
        assertTrue(linea.estaCompleta());
    }
}
