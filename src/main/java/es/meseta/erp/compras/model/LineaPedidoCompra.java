package es.meseta.erp.compras.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Línea de un pedido de compra.
 *
 * <p>{@code productoId} es una referencia a Inventario. El precio unitario se
 * copia del catálogo del proveedor al crear la línea, de modo que un cambio
 * posterior de precio en el catálogo no altera el pedido ya grabado.</p>
 */
@Entity
@Table(name = "linea_pedido_compra")
public class LineaPedidoCompra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pedido_id", nullable = false)
    private PedidoCompra pedido;

    @Column(name = "producto_id", nullable = false)
    private Long productoId;

    @Column(nullable = false)
    private Integer cantidad;

    /** Unidades ya recibidas (la rellena la recepción, paquete C). */
    @Column(name = "cantidad_recibida", nullable = false)
    private Integer cantidadRecibida = 0;

    @Column(name = "precio_unitario", nullable = false, precision = 12, scale = 2)
    private BigDecimal precioUnitario;

    protected LineaPedidoCompra() {
        // Constructor requerido por JPA.
    }

    public LineaPedidoCompra(Long productoId, Integer cantidad, BigDecimal precioUnitario) {
        this.productoId = productoId;
        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;
        this.cantidadRecibida = 0;
    }

    /**
     * Importe de la línea = cantidad × precio unitario, redondeado HALF_UP a 2 decimales.
     */
    public BigDecimal getImporte() {
        return precioUnitario
                .multiply(BigDecimal.valueOf(cantidad))
                .setScale(2, RoundingMode.HALF_UP);
    }

    /** Unidades que faltan por recibir. */
    public int getCantidadPendiente() {
        return cantidad - cantidadRecibida;
    }

    public boolean estaCompleta() {
        return getCantidadPendiente() <= 0;
    }

    /**
     * Suma unidades recibidas. No se puede recibir más de lo pendiente.
     *
     * @throws IllegalArgumentException si la cantidad no es positiva o supera lo pendiente
     */
    public void registrarRecepcion(int unidades) {
        if (unidades <= 0 || unidades > getCantidadPendiente()) {
            throw new IllegalArgumentException("Cantidad a recibir no válida: " + unidades
                    + " (pendiente " + getCantidadPendiente() + ")");
        }
        this.cantidadRecibida += unidades;
    }

    public Long getId() {
        return id;
    }

    public PedidoCompra getPedido() {
        return pedido;
    }

    void setPedido(PedidoCompra pedido) {
        this.pedido = pedido;
    }

    public Long getProductoId() {
        return productoId;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public Integer getCantidadRecibida() {
        return cantidadRecibida;
    }

    public void setCantidadRecibida(Integer cantidadRecibida) {
        this.cantidadRecibida = cantidadRecibida;
    }

    public BigDecimal getPrecioUnitario() {
        return precioUnitario;
    }
}
