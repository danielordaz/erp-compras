package es.meseta.erp.compras.client.dto;

/**
 * Empleado de RRHH (integración I5, {@code GET /api/empleados/{id}}).
 *
 * <p>Se modela solo el subconjunto de campos que Compras necesita para
 * validar al solicitante (y, en el paquete C, al aprobador). Los demás
 * campos del contrato de RRHH se ignoran al deserializar.</p>
 *
 * @param rol    COMERCIAL, COMPRAS, DIRECCION, ALMACEN, ADMINISTRACION...
 * @param activo {@code null} se interpreta como activo (por si RRHH no lo envía)
 */
public record EmpleadoDTO(
        Long id,
        String nombre,
        String apellidos,
        String rol,
        Boolean activo
) {

    public boolean estaActivo() {
        return activo == null || activo;
    }

    public String nombreCompleto() {
        if (apellidos == null || apellidos.isBlank()) {
            return nombre;
        }
        return nombre + " " + apellidos;
    }
}
