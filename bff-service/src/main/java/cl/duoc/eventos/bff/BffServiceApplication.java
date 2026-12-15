package cl.duoc.eventos.bff;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * BFF (Backend for Frontend): único microservicio expuesto a Internet (a través del API Gateway).
 * Orquesta el servicio de eventos y el de tickets, produce y consume mensajes en RabbitMQ y sirve el frontend.
 */
@SpringBootApplication
public class BffServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(BffServiceApplication.class, args);
    }
}
