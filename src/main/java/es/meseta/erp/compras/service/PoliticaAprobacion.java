package es.meseta.erp.compras.service;

import java.math.BigDecimal;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Regla del umbral de aprobación (paquete C).
 *
 * <p>Pedidos de más de {@code compras.umbral-aprobacion} euros (3.000 por
 * defecto) solo los aprueba alguien con rol DIRECCION; hasta ese importe,
 * rol COMPRAS o DIRECCION. El umbral es estricto: un pedido de 3.000,00 €
 * exactos lo puede aprobar Compras.</p>
 */
@Component
public class PoliticaAprobacion {

    public static final BigDecimal UMBRAL_POR_DEFECTO = new BigDecimal("3000");

    static final Set<String> ROLES_HASTA_UMBRAL = Set.of("COMPRAS", "DIRECCION");
    static final Set<String> ROLES_SOBRE_UMBRAL = Set.of("DIRECCION");

    private final BigDecimal umbral;

    public PoliticaAprobacion(@Value("${compras.umbral-aprobacion:3000}") BigDecimal umbral) {
        this.umbral = umbral;
    }

    /** Política con el umbral por defecto (para tests y mappers sin Spring). */
    public static PoliticaAprobacion porDefecto() {
        return new PoliticaAprobacion(UMBRAL_POR_DEFECTO);
    }

    public BigDecimal getUmbral() {
        return umbral;
    }

    public boolean requiereDireccion(BigDecimal total) {
        return total != null && total.compareTo(umbral) > 0;
    }

    /** Roles que pueden aprobar un pedido con este total. */
    public Set<String> rolesAprobadores(BigDecimal total) {
        return requiereDireccion(total) ? ROLES_SOBRE_UMBRAL : ROLES_HASTA_UMBRAL;
    }
}
