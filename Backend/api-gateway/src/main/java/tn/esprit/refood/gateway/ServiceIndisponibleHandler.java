package tn.esprit.refood.gateway;

import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebExceptionHandler;
import reactor.core.publisher.Mono;

import java.net.SocketException;
import java.nio.charset.StandardCharsets;

/**
 * Un microservice qui vient de s'arrêter reste quelques secondes dans le cache Eureka :
 * la connexion échoue et la Gateway répondrait 500. On renvoie un 503 explicite.
 */
@Component
@Order(-2)
public class ServiceIndisponibleHandler implements WebExceptionHandler {

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        ServerHttpResponse response = exchange.getResponse();
        if (response.isCommitted() || !connexionImpossible(ex)) {
            return Mono.error(ex);
        }
        response.setStatusCode(HttpStatus.SERVICE_UNAVAILABLE);
        response.getHeaders().setContentType(MediaType.APPLICATION_PROBLEM_JSON);
        String corps = "{\"title\":\"Service Unavailable\",\"status\":503,"
                + "\"detail\":\"Ce service est momentanément indisponible, réessayez plus tard\"}";
        DataBuffer buffer = response.bufferFactory().wrap(corps.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }

    private boolean connexionImpossible(Throwable ex) {
        for (Throwable t = ex; t != null; t = t.getCause()) {
            if (t instanceof SocketException) {
                return true;
            }
        }
        return false;
    }
}
