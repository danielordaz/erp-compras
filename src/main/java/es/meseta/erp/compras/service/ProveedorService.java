package es.meseta.erp.compras.service;

import es.meseta.erp.compras.dto.ProveedorRequest;
import es.meseta.erp.compras.dto.ProveedorResponse;
import es.meseta.erp.compras.exception.RecursoNoEncontradoException;
import es.meseta.erp.compras.exception.ReglaNegocioException;
import es.meseta.erp.compras.model.Proveedor;
import es.meseta.erp.compras.repository.ProveedorRepository;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lógica de negocio de proveedores del paquete A.
 */
@Service
public class ProveedorService {

    private final ProveedorRepository proveedorRepository;
    private final ProveedorMapper mapper;

    public ProveedorService(ProveedorRepository proveedorRepository, ProveedorMapper mapper) {
        this.proveedorRepository = proveedorRepository;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<ProveedorResponse> listar(String q, Boolean activo) {
        Specification<Proveedor> spec = Specification.unrestricted();

        if (q != null && !q.isBlank()) {
            String like = "%" + q.trim().toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("cif")), like),
                    cb.like(cb.lower(root.get("razonSocial")), like)));
        }

        if (activo != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("activo"), activo));
        }

        return proveedorRepository.findAll(spec, Sort.by(Sort.Direction.ASC, "razonSocial"))
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProveedorResponse obtener(Long id) {
        return mapper.toResponse(buscar(id));
    }

    @Transactional
    public ProveedorResponse crear(ProveedorRequest request) {
        if (proveedorRepository.existsByCifIgnoreCase(request.cif())) {
            throw new ReglaNegocioException("Ya existe un proveedor con el CIF " + request.cif());
        }

        Proveedor proveedor = new Proveedor(
                request.cif(),
                request.razonSocial(),
                request.email(),
                request.telefono(),
                request.direccion(),
                request.condicionesPago());

        return mapper.toResponse(proveedorRepository.save(proveedor));
    }

    @Transactional
    public ProveedorResponse actualizar(Long id, ProveedorRequest request) {
        Proveedor proveedor = buscar(id);

        if (proveedorRepository.existsByCifIgnoreCaseAndIdNot(request.cif(), id)) {
            throw new ReglaNegocioException("Ya existe otro proveedor con el CIF " + request.cif());
        }

        proveedor.setCif(request.cif());
        proveedor.setRazonSocial(request.razonSocial());
        proveedor.setEmail(request.email());
        proveedor.setTelefono(request.telefono());
        proveedor.setDireccion(request.direccion());
        proveedor.setCondicionesPago(request.condicionesPago());

        return mapper.toResponse(proveedorRepository.save(proveedor));
    }

    @Transactional
    public void darDeBaja(Long id) {
        Proveedor proveedor = buscar(id);
        proveedor.darDeBaja();
        proveedorRepository.save(proveedor);
    }

    private Proveedor buscar(Long id) {
        return proveedorRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el proveedor con id " + id));
    }
}
