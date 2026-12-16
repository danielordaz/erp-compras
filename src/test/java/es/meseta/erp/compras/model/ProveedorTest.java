package es.meseta.erp.compras.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ProveedorTest {

    @Test
    void mantieneLaRelacionConElCatalogo() {
        Proveedor proveedor = new Proveedor(
                "B12345678", "Distrinfo Castilla", "compras@distrinfo.example",
                "983123456", "Calle Mayor 10", "30 días");

        ProductoProveedor producto = new ProductoProveedor(
                proveedor, 2L, "MON-024-DI", new BigDecimal("110.50"), 5, true);
        proveedor.agregarProducto(producto);

        assertEquals(1, proveedor.getCatalogo().size());
        assertSame(proveedor, producto.getProveedor());
    }

    @Test
    void laBajaEsLogica() {
        Proveedor proveedor = new Proveedor(
                "B12345678", "Distrinfo Castilla", "compras@distrinfo.example",
                "983123456", "Calle Mayor 10", "30 días");

        assertTrue(proveedor.isActivo());
        proveedor.darDeBaja();
        assertFalse(proveedor.isActivo());
        proveedor.activar();
        assertTrue(proveedor.isActivo());
    }
}
