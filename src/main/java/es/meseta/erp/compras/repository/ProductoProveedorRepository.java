package es.meseta.erp.compras.repository;

import es.meseta.erp.compras.model.ProductoProveedor;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductoProveedorRepository extends JpaRepository<ProductoProveedor, Long> {

    List<ProductoProveedor> findByProveedorId(Long proveedorId);

    Optional<ProductoProveedor> findByIdAndProveedorId(Long id, Long proveedorId);

    boolean existsByProveedorIdAndProductoId(Long proveedorId, Long productoId);

    boolean existsByProveedorIdAndProductoIdAndIdNot(Long proveedorId, Long productoId, Long id);

    @Query("""
            select pp from ProductoProveedor pp
            join pp.proveedor p
            where pp.productoId = :productoId
              and p.activo = true
            order by pp.preferente desc, pp.precioCompra asc
            """)
    List<ProductoProveedor> buscarProveedoresActivosDeProducto(@Param("productoId") Long productoId);
}
