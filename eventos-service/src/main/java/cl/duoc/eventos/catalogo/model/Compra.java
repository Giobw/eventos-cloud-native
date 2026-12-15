package cl.duoc.eventos.catalogo.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Compra de entradas: queda el resumen con cantidad, precio unitario y total. */
@Entity
@Table(name = "compras")
public class Compra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long eventoId;

    @Column(nullable = false, length = 50)
    private String eventoCodigo;

    @Column(nullable = false, length = 120)
    private String eventoNombre;

    @Column(nullable = false)
    private LocalDateTime eventoFecha;

    @Column(nullable = false, length = 50)
    private String userId;

    @Column(nullable = false, length = 120)
    private String userName;

    @Column(nullable = false)
    private int cantidad;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal precioUnitario;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal total;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    protected Compra() {
    }

    public Compra(Evento evento, String userId, String userName, int cantidad) {
        this.eventoId = evento.getId();
        this.eventoCodigo = evento.getCodigo();
        this.eventoNombre = evento.getNombre();
        this.eventoFecha = evento.getFecha();
        this.userId = userId;
        this.userName = userName;
        this.cantidad = cantidad;
        this.precioUnitario = evento.getPrecio();
        this.total = evento.getPrecio().multiply(BigDecimal.valueOf(cantidad));
    }

    @PrePersist
    void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getEventoId() { return eventoId; }
    public String getEventoCodigo() { return eventoCodigo; }
    public String getEventoNombre() { return eventoNombre; }
    public LocalDateTime getEventoFecha() { return eventoFecha; }
    public String getUserId() { return userId; }
    public String getUserName() { return userName; }
    public int getCantidad() { return cantidad; }
    public BigDecimal getPrecioUnitario() { return precioUnitario; }
    public BigDecimal getTotal() { return total; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
