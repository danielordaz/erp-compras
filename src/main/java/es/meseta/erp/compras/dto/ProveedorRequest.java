package es.meseta.erp.compras.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Petición para crear o modificar un proveedor.
 */
public record ProveedorRequest(
        @NotBlank @Size(max = 20) String cif,
        @NotBlank @Size(max = 150) String razonSocial,
        @NotBlank @Email @Size(max = 150) String email,
        @NotBlank @Size(max = 30) String telefono,
        @NotBlank @Size(max = 255) String direccion,
        @NotBlank @Size(max = 100) String condicionesPago
) {
}
