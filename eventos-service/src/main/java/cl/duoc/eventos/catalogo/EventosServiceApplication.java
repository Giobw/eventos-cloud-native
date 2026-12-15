package cl.duoc.eventos.catalogo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Microservicio de eventos y compras (catálogo de eventos, cantidad de entradas, precio unitario y total). */
@SpringBootApplication
public class EventosServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(EventosServiceApplication.class, args);
    }
}
