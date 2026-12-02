package es.meseta.erp.compras.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Petición para añadir o modificar un producto del catálogo de un proveedor.
 */
public record ProductoProveedorRequest(
        @NotNull @Positive Long productoId,
        @NotBlank @Size(max = 50) String referenciaProveedor,
        @NotNull @DecimalMin("0.01") BigDecimal precioCompra,
        @NotNull @Min(0) Integer plazoEntregaDias,
        boolean preferente
) {
}
