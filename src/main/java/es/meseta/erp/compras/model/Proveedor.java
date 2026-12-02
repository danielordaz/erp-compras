package es.meseta.erp.compras.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.ArrayList;
import java.util.List;

/**
 * Proveedor del módulo de Compras.
 *
 * <p>Entidad JPA que se guarda en {@code compras-db}. No se devuelve nunca
 * directamente desde el controller: para eso están los DTOs.</p>
 */
@Entity
@Table(name = "proveedor",
        uniqueConstraints = @UniqueConstraint(name = "uk_proveedor_cif", columnNames = "cif"))
public class Proveedor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String cif;

    @Column(name = "razon_social", nullable = false, length = 150)
    private String razonSocial;

    @Column(nullable = false, length = 150)
    private String email;

    @Column(nullable = false, length = 30)
    private String telefono;

    @Column(nullable = false, length = 255)
    private String direccion;

    @Column(name = "condiciones_pago", nullable = false, length = 100)
    private String condicionesPago;

    @Column(nullable = false)
    private boolean activo = true;

    @OneToMany(mappedBy = "proveedor", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<ProductoProveedor> catalogo = new ArrayList<>();

    protected Proveedor() {
        // Constructor requerido por JPA.
    }

    public Proveedor(String cif, String razonSocial, String email, String telefono,
            String direccion, String condicionesPago) {
        this.cif = cif;
        this.razonSocial = razonSocial;
        this.email = email;
        this.telefono = telefono;
        this.direccion = direccion;
        this.condicionesPago = condicionesPago;
        this.activo = true;
    }

    public void agregarProducto(ProductoProveedor producto) {
        producto.setProveedor(this);
        this.catalogo.add(producto);
    }

    public void quitarProducto(ProductoProveedor producto) {
        producto.setProveedor(null);
        this.catalogo.remove(producto);
    }

    public void darDeBaja() {
        this.activo = false;
    }

    public void activar() {
        this.activo = true;
    }

    public Long getId() {
        return id;
    }

    public String getCif() {
        return cif;
    }

    public void setCif(String cif) {
        this.cif = cif;
    }

    public String getRazonSocial() {
        return razonSocial;
    }

    public void setRazonSocial(String razonSocial) {
        this.razonSocial = razonSocial;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getCondicionesPago() {
        return condicionesPago;
    }

    public void setCondicionesPago(String condicionesPago) {
        this.condicionesPago = condicionesPago;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public List<ProductoProveedor> getCatalogo() {
        return catalogo;
    }
}
