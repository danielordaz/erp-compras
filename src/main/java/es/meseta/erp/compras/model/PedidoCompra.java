package es.meseta.erp.compras.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Pedido de compra a un proveedor (paquete B).
 *
 * <p>{@code solicitanteId} y {@code aprobadorId} son referencias a empleados
 * de RRHH (integración I5). El total es la suma de los importes de las líneas
 * a precio de compra, con 2 decimales.</p>
 */
@Entity
@Table(name = "pedido_compra",
        uniqueConstraints = @UniqueConstraint(name = "uk_pedido_compra_numero", columnNames = "numero"))
public class PedidoCompra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Numeración correlativa por año: PC-2026-0001. */
    @Column(nullable = false, unique = true, length = 20)
    private String numero;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(name = "fecha_entrega_prevista")
    private LocalDate fechaEntregaPrevista;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proveedor_id", nullable = false)
    private Proveedor proveedor;

    @Column(name = "solicitante_id", nullable = false)
    private Long solicitanteId;

    /** Lo rellena el flujo de aprobación (paquete C). */
    @Column(name = "aprobador_id")
    private Long aprobadorId;

    /** Fecha en la que se recibió toda la mercancía (paquete C). */
    @Column(name = "fecha_recepcion")
    private LocalDate fechaRecepcion;

    /** Motivo del último rechazo; se limpia al volver a solicitar aprobación. */
    @Column(name = "motivo_rechazo", length = 500)
    private String motivoRechazo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EstadoPedidoCompra estado = EstadoPedidoCompra.BORRADOR;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total = BigDecimal.ZERO.setScale(2);

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<LineaPedidoCompra> lineas = new ArrayList<>();

    protected PedidoCompra() {
        // Constructor requerido por JPA.
    }

    public PedidoCompra(String numero, LocalDate fecha, Proveedor proveedor, Long solicitanteId) {
        this.numero = numero;
        this.fecha = fecha;
        this.proveedor = proveedor;
        this.solicitanteId = solicitanteId;
        this.estado = EstadoPedidoCompra.BORRADOR;
    }

    /** Solo se puede modificar un pedido en BORRADOR. */
    public boolean esEditable() {
        return estado == EstadoPedidoCompra.BORRADOR;
    }

    public void agregarLinea(LineaPedidoCompra linea) {
        linea.setPedido(this);
        lineas.add(linea);
        recalcularTotal();
    }

    /**
     * Sustituye todas las líneas (edición en BORRADOR). Las antiguas se borran
     * por {@code orphanRemoval}.
     */
    public void reemplazarLineas(List<LineaPedidoCompra> nuevas) {
        lineas.clear();
        nuevas.forEach(this::agregarLinea);
        recalcularTotal();
    }

    /** total = Σ importe de línea, redondeado HALF_UP a 2 decimales. */
    public void recalcularTotal() {
        this.total = lineas.stream()
                .map(LineaPedidoCompra::getImporte)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public Long getId() {
        return id;
    }

    public String getNumero() {
        return numero;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public LocalDate getFechaEntregaPrevista() {
        return fechaEntregaPrevista;
    }

    public void setFechaEntregaPrevista(LocalDate fechaEntregaPrevista) {
        this.fechaEntregaPrevista = fechaEntregaPrevista;
    }

    public Proveedor getProveedor() {
        return proveedor;
    }

    public void setProveedor(Proveedor proveedor) {
        this.proveedor = proveedor;
    }

    public Long getSolicitanteId() {
        return solicitanteId;
    }

    public void setSolicitanteId(Long solicitanteId) {
        this.solicitanteId = solicitanteId;
    }

    public Long getAprobadorId() {
        return aprobadorId;
    }

    public void setAprobadorId(Long aprobadorId) {
        this.aprobadorId = aprobadorId;
    }

    public LocalDate getFechaRecepcion() {
        return fechaRecepcion;
    }

    public void setFechaRecepcion(LocalDate fechaRecepcion) {
        this.fechaRecepcion = fechaRecepcion;
    }

    public String getMotivoRechazo() {
        return motivoRechazo;
    }

    public void setMotivoRechazo(String motivoRechazo) {
        this.motivoRechazo = motivoRechazo;
    }

    /** true si todas las líneas tienen recibida toda la cantidad pedida. */
    public boolean estaCompletamenteRecibido() {
        return !lineas.isEmpty() && lineas.stream().allMatch(LineaPedidoCompra::estaCompleta);
    }

    public EstadoPedidoCompra getEstado() {
        return estado;
    }

    public void setEstado(EstadoPedidoCompra estado) {
        this.estado = estado;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public List<LineaPedidoCompra> getLineas() {
        return lineas;
    }
}
