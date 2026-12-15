package cl.duoc.eventos.catalogo.service;

import cl.duoc.eventos.catalogo.dto.CompraRequest;
import cl.duoc.eventos.catalogo.exception.ConflictException;
import cl.duoc.eventos.catalogo.exception.NotFoundException;
import cl.duoc.eventos.catalogo.model.Compra;
import cl.duoc.eventos.catalogo.model.Evento;
import cl.duoc.eventos.catalogo.repository.CompraRepository;
import cl.duoc.eventos.catalogo.repository.EventoRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CompraServiceTest {

    private final CompraRepository compras = mock(CompraRepository.class);
    private final EventoRepository eventos = mock(EventoRepository.class);
    private final CompraService service = new CompraService(compras, eventos);

    private Evento evento(int disponibles) {
        return new Evento("EVT-001", "Concierto Rock", LocalDateTime.of(2027, 1, 15, 20, 0),
                new BigDecimal("25000.00"), disponibles);
    }

    @Test
    void calculaElTotalYDescuentaLasEntradas() {
        Evento evento = evento(10);
        when(eventos.findByIdForUpdate(1L)).thenReturn(Optional.of(evento));
        when(compras.save(any(Compra.class))).thenAnswer(inv -> inv.getArgument(0));

        Compra compra = service.comprar(new CompraRequest(1L, 3, "USR-100", "Ana"));

        assertEquals(3, compra.getCantidad());
        assertEquals(new BigDecimal("25000.00"), compra.getPrecioUnitario());
        assertEquals(new BigDecimal("75000.00"), compra.getTotal());
        assertEquals("EVT-001", compra.getEventoCodigo());
        assertEquals(7, evento.getEntradasDisponibles());
    }

    @Test
    void noVendeMasEntradasDeLasDisponibles() {
        when(eventos.findByIdForUpdate(1L)).thenReturn(Optional.of(evento(2)));

        assertThrows(ConflictException.class,
                () -> service.comprar(new CompraRequest(1L, 3, "USR-100", "Ana")));
        verify(compras, never()).save(any());
    }

    @Test
    void eventoInexistenteDevuelveNotFound() {
        when(eventos.findByIdForUpdate(9L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> service.comprar(new CompraRequest(9L, 1, "USR-100", "Ana")));
    }

    @Test
    void cancelarDevuelveLasEntradasAlEvento() {
        Evento evento = evento(7);
        Compra compra = new Compra(evento, "USR-100", "Ana", 3);
        when(compras.findById(5L)).thenReturn(Optional.of(compra));
        when(eventos.findByIdForUpdate(any())).thenReturn(Optional.of(evento));

        service.cancelar(5L);

        assertEquals(10, evento.getEntradasDisponibles());
        verify(compras).delete(compra);
    }
}
