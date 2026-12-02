package es.meseta.erp.compras.repository;

import es.meseta.erp.compras.model.Proveedor;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface ProveedorRepository extends JpaRepository<Proveedor, Long>,
        JpaSpecificationExecutor<Proveedor> {

    Optional<Proveedor> findByCifIgnoreCase(String cif);

    boolean existsByCifIgnoreCase(String cif);

    boolean existsByCifIgnoreCaseAndIdNot(String cif, Long id);

    List<Proveedor> findByActivoTrue();
}
