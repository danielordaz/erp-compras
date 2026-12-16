package es.meseta.erp.compras.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PoliticaAprobacionTest {

    private final PoliticaAprobacion politica = PoliticaAprobacion.porDefecto();

    @Test
    void elUmbralEsEstricto() {
        assertFalse(politica.requiereDireccion(new BigDecimal("3000.00")));
        assertTrue(politica.requiereDireccion(new BigDecimal("3000.01")));
    }

    @Test
    void rolesSegunImporte() {
        assertEquals(Set.of("COMPRAS", "DIRECCION"), politica.rolesAprobadores(new BigDecimal("150.00")));
        assertEquals(Set.of("DIRECCION"), politica.rolesAprobadores(new BigDecimal("3315.00")));
    }

    @Test
    void elUmbralEsParametrizable() {
        PoliticaAprobacion baja = new PoliticaAprobacion(new BigDecimal("500"));
        assertTrue(baja.requiereDireccion(new BigDecimal("600")));
    }
}
