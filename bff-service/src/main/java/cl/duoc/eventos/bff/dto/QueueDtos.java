package cl.duoc.eventos.bff.dto;

import cl.duoc.eventos.bff.model.MensajeGuardado;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class QueueDtos {

    private QueueDtos() {
    }

    public record QueueStatus(String queue1, long messagesInQueue1, String queue2, long messagesInQueue2) {
    }

    public record ConsumeResult(int requested, int consumed, int savedInDatabase, int duplicates,
                                int sentToErrorQueue, long remainingInQueue1, long totalInErrorQueue) {
    }

    public record ErrorMessage(String body, String errorReason, String failedAt, String originalQueue,
                               Map<String, Object> headers) {
    }

    public record SavedMessage(Long id, String messageId, String tipo, Long compraId, Long ticketId,
                               String eventId, String userId, LocalDateTime occurredAt, LocalDateTime savedAt) {
        public static SavedMessage from(MensajeGuardado m) {
            return new SavedMessage(m.getId(), m.getMessageId(), m.getTipo(), m.getCompraId(), m.getTicketId(),
                    m.getEventId(), m.getUserId(), m.getOccurredAt(), m.getSavedAt());
        }
    }

    public record ErrorMessages(long totalInErrorQueue, List<ErrorMessage> messages) {
    }
}
