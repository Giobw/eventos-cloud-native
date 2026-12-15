package cl.duoc.eventos.catalogo.config;

import cl.duoc.eventos.catalogo.model.Evento;
import cl.duoc.eventos.catalogo.repository.EventoRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Carga eventos de ejemplo si el catálogo está vacío (equivale a sql/02_datos_iniciales.sql). */
@Configuration
public class DataInitializer {

    @Bean
    ApplicationRunner cargarEventosIniciales(EventoRepository repository,
                                             @Value("${app.seed-events:true}") boolean seed) {
        return args -> {
            if (!seed || repository.count() > 0) {
                return;
            }
            repository.save(new Evento("EVT-001", "Concierto Rock Santiago",
                    LocalDateTime.of(2027, 1, 15, 20, 0), new BigDecimal("25000.00"), 200));
            repository.save(new Evento("EVT-002", "Festival de Jazz Valparaíso",
                    LocalDateTime.of(2027, 2, 6, 19, 30), new BigDecimal("18000.00"), 150));
            repository.save(new Evento("EVT-003", "Obra de Teatro: La Pérgola",
                    LocalDateTime.of(2027, 2, 20, 21, 0), new BigDecimal("12000.00"), 80));
        };
    }
}
