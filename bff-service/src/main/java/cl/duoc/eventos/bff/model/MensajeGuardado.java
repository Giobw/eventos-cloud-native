package cl.duoc.eventos.bff.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/** Mensaje consumido de la cola 1 y guardado en la base relacional en la nube (tabla mensajes_cola). */
@Entity
@Table(name = "mensajes_cola")
public class MensajeGuardado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identificador único del mensaje (evita guardar duplicados). */
    @Column(nullable = false, unique = true, length = 36)
    private String messageId;

    @Column(nullable = false, length = 30)
    private String tipo;

    private Long compraId;

    private Long ticketId;

    @Column(length = 50)
    private String eventId;

    @Column(length = 50)
    private String userId;

    /** Contenido completo del mensaje en JSON. */
    @Column(nullable = false, length = 4000)
    private String payload;

    @Column(nullable = false)
    private LocalDateTime occurredAt;

    @Column(nullable = false)
    private LocalDateTime savedAt;

    protected MensajeGuardado() {
    }

    public MensajeGuardado(String messageId, String tipo, Long compraId, Long ticketId, String eventId,
                           String userId, String payload, LocalDateTime occurredAt) {
        this.messageId = messageId;
        this.tipo = tipo;
        this.compraId = compraId;
        this.ticketId = ticketId;
        this.eventId = eventId;
        this.userId = userId;
        this.payload = payload;
        this.occurredAt = occurredAt;
        this.savedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getMessageId() { return messageId; }
    public String getTipo() { return tipo; }
    public Long getCompraId() { return compraId; }
    public Long getTicketId() { return ticketId; }
    public String getEventId() { return eventId; }
    public String getUserId() { return userId; }
    public String getPayload() { return payload; }
    public LocalDateTime getOccurredAt() { return occurredAt; }
    public LocalDateTime getSavedAt() { return savedAt; }
}
