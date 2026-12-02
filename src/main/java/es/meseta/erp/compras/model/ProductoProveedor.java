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
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;

/**
 * Producto que un proveedor suministra, con su precio de compra y plazo.
 *
 * <p>{@code productoId} es una referencia a Inventario; no hay una tabla
 * local de productos.</p>
 */
@Entity
@Table(name = "producto_proveedor",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_producto_proveedor",
                columnNames = {"proveedor_id", "producto_id"}))
public class ProductoProveedor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proveedor_id", nullable = false)
    private Proveedor proveedor;

    @Column(name = "producto_id", nullable = false)
    private Long productoId;

    @Column(name = "referencia_proveedor", nullable = false, length = 50)
    private String referenciaProveedor;

    @Column(name = "precio_compra", nullable = false, precision = 12, scale = 2)
    private BigDecimal precioCompra;

    @Column(name = "plazo_entrega_dias", nullable = false)
    private Integer plazoEntregaDias;

    @Column(nullable = false)
    private boolean preferente;

    protected ProductoProveedor() {
        // Constructor requerido por JPA.
    }

    public ProductoProveedor(Proveedor proveedor, Long productoId, String referenciaProveedor,
            BigDecimal precioCompra, Integer plazoEntregaDias, boolean preferente) {
        this.proveedor = proveedor;
        this.productoId = productoId;
        this.referenciaProveedor = referenciaProveedor;
        this.precioCompra = precioCompra;
        this.plazoEntregaDias = plazoEntregaDias;
        this.preferente = preferente;
    }

    public Long getId() {
        return id;
    }

    public Proveedor getProveedor() {
        return proveedor;
    }

    public void setProveedor(Proveedor proveedor) {
        this.proveedor = proveedor;
    }

    public Long getProductoId() {
        return productoId;
    }

    public void setProductoId(Long productoId) {
        this.productoId = productoId;
    }

    public String getReferenciaProveedor() {
        return referenciaProveedor;
    }

    public void setReferenciaProveedor(String referenciaProveedor) {
        this.referenciaProveedor = referenciaProveedor;
    }

    public BigDecimal getPrecioCompra() {
        return precioCompra;
    }

    public void setPrecioCompra(BigDecimal precioCompra) {
        this.precioCompra = precioCompra;
    }

    public Integer getPlazoEntregaDias() {
        return plazoEntregaDias;
    }

    public void setPlazoEntregaDias(Integer plazoEntregaDias) {
        this.plazoEntregaDias = plazoEntregaDias;
    }

    public boolean isPreferente() {
        return preferente;
    }

    public void setPreferente(boolean preferente) {
        this.preferente = preferente;
    }
}
