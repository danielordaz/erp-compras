package es.meseta.erp.compras.dto;

/**
 * Proveedor devuelto por la API.
 */
public record ProveedorResponse(
        Long id,
        String cif,
        String razonSocial,
        String email,
        String telefono,
        String direccion,
        String condicionesPago,
        boolean activo
) {
}
