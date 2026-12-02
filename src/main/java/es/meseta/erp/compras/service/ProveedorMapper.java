package es.meseta.erp.compras.service;

import es.meseta.erp.compras.dto.ProveedorResponse;
import es.meseta.erp.compras.model.Proveedor;
import org.springframework.stereotype.Component;

/**
 * Convierte entidades de proveedor en DTOs de la API.
 */
@Component
public class ProveedorMapper {

    public ProveedorResponse toResponse(Proveedor proveedor) {
        return new ProveedorResponse(
                proveedor.getId(),
                proveedor.getCif(),
                proveedor.getRazonSocial(),
                proveedor.getEmail(),
                proveedor.getTelefono(),
                proveedor.getDireccion(),
                proveedor.getCondicionesPago(),
                proveedor.isActivo()
        );
    }
}
