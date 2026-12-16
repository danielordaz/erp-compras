package es.meseta.erp.compras.repository;

import es.meseta.erp.compras.model.PedidoCompra;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface PedidoCompraRepository extends JpaRepository<PedidoCompra, Long>,
        JpaSpecificationExecutor<PedidoCompra> {

    /**
     * Último pedido de un año (p. ej. prefijo {@code PC-2026-}) para calcular
     * el siguiente número correlativo. El sufijo tiene 4 cifras con ceros a la
     * izquierda, así que el orden alfabético coincide con el numérico.
     */
    Optional<PedidoCompra> findTopByNumeroStartingWithOrderByNumeroDesc(String prefijo);
}
