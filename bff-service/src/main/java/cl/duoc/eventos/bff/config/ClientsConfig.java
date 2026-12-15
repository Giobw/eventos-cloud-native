package cl.duoc.eventos.bff.config;

import cl.duoc.eventos.bff.client.DownstreamClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** Clientes hacia los microservicios internos (solo alcanzables dentro de la red Docker, no desde Internet). */
@Configuration
public class ClientsConfig {

    @Bean
    @Qualifier("ticketsClient")
    public DownstreamClient ticketsClient(RestClient.Builder builder,
                                          @Value("${app.services.tickets-url}") String url) {
        return new DownstreamClient(build(builder, url));
    }

    @Bean
    @Qualifier("eventosClient")
    public DownstreamClient eventosClient(RestClient.Builder builder,
                                          @Value("${app.services.eventos-url}") String url) {
        return new DownstreamClient(build(builder, url));
    }

    private static RestClient build(RestClient.Builder builder, String baseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(30000); // generar un PDF y subirlo a S3 puede tardar unos segundos
        return builder.baseUrl(baseUrl).requestFactory(factory).build();
    }
}
