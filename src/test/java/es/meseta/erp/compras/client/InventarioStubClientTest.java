package es.meseta.erp.compras.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.meseta.erp.compras.exception.RecursoNoEncontradoException;
import org.junit.jupiter.api.Test;

class InventarioStubClientTest {

    private final InventarioStubClient inventario = new InventarioStubClient();

    @Test
    void devuelveProductosSemilla() {
        var monitor = inventario.obtenerProducto(2L);

        assertEquals("MON-024", monitor.sku());
        assertEquals("Monitor 24\"", monitor.nombre());
        assertEquals(6, monitor.stockActual());
        assertEquals(5, monitor.stockMinimo());
        assertTrue(monitor.activo());
    }

    @Test
    void devuelve404SiElProductoNoExiste() {
        assertThrows(RecursoNoEncontradoException.class, () -> inventario.obtenerProducto(99L));
    }
}
