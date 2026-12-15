package cl.duoc.eventos.catalogo.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Evento a la venta: nombre, fecha y precio (más las entradas que aún quedan disponibles). */
@Entity
@Table(name = "eventos")
public class Evento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Código corto del evento (EVT-001). Es el eventId que usan los tickets y las carpetas de S3. */
    @Column(nullable = false, unique = true, length = 50)
    private String codigo;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(nullable = false)
    private LocalDateTime fecha;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal precio;

    @Column(nullable = false)
    private int entradasDisponibles;

    protected Evento() {
    }

    public Evento(String codigo, String nombre, LocalDateTime fecha, BigDecimal precio, int entradasDisponibles) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.fecha = fecha;
        this.precio = precio;
        this.entradasDisponibles = entradasDisponibles;
    }

    public Long getId() { return id; }
    public String getCodigo() { return codigo; }
    public String getNombre() { return nombre; }
    public LocalDateTime getFecha() { return fecha; }
    public BigDecimal getPrecio() { return precio; }
    public int getEntradasDisponibles() { return entradasDisponibles; }
    public void setEntradasDisponibles(int entradasDisponibles) { this.entradasDisponibles = entradasDisponibles; }
}
