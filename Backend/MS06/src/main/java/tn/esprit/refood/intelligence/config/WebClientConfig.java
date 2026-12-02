package tn.esprit.refood.intelligence.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * Configuration WebClient pour appeler le service Python ML.
 */
@Configuration
public class WebClientConfig {

    @Value("${ml.service.url:http://localhost:8001}")
    private String mlServiceUrl;

    @Bean
    public WebClient webClient() {
        return WebClient.builder()
                .baseUrl(mlServiceUrl)
                .build();
    }
}
