package tn.esprit.refood.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
@EnableDiscoveryClient
public class ApiGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }

    @Bean
    public RouteLocator gatewayRoutes(RouteLocatorBuilder builder) {
        return builder.routes()
                // MS01 - Offers & Stocks
                .route("ms01-offers", r -> r
                        .path("/api/offres/**", "/api/commandes/**", "/api/paiements/**")
                        .filters(f -> f.stripPrefix(1))
                        .uri("lb://ms01-offers"))
                // MS02 - Articles & Blog
                .route("ms02-articles", r -> r
                        .path("/api/articles/**", "/api/comments/**", "/api/categories/**")
                        .filters(f -> f.stripPrefix(1))
                        .uri("lb://ms02-articles"))
                // MS03 - Events
                .route("ms03-events", r -> r
                        .path("/api/events/**")
                        .filters(f -> f.stripPrefix(1))
                        .uri("lb://ms03-events"))
                // MS04 - Donations & Associations
                .route("ms04-donations", r -> r
                        .path("/api/donations/**", "/api/needs/**", "/api/associations/**")
                        .filters(f -> f.stripPrefix(1))
                        .uri("lb://ms04-donations"))
                // MS05 - Recipes
                .route("ms05-recipes", r -> r
                        .path("/api/recettes/**", "/api/ingredients/**", "/api/garde-manger/**", "/api/favoris/**")
                        .filters(f -> f.stripPrefix(1))
                        .uri("lb://ms05-recipes"))
                // MS06 - Food Intelligence
                .route("ms06-intelligence", r -> r
                        .path("/api/predictions/**", "/api/recommendations/**", "/api/analysis/**")
                        .filters(f -> f.stripPrefix(1))
                        .uri("lb://ms06-intelligence"))
                // Documentation OpenAPI de chaque microservice
                .route("docs-ms01", r -> r
                        .path("/api-docs/ms01")
                        .filters(f -> f.setPath("/v3/api-docs"))
                        .uri("lb://ms01-offers"))
                .route("docs-ms02", r -> r
                        .path("/api-docs/ms02")
                        .filters(f -> f.setPath("/v3/api-docs"))
                        .uri("lb://ms02-articles"))
                .route("docs-ms03", r -> r
                        .path("/api-docs/ms03")
                        .filters(f -> f.setPath("/v3/api-docs"))
                        .uri("lb://ms03-events"))
                .route("docs-ms04", r -> r
                        .path("/api-docs/ms04")
                        .filters(f -> f.setPath("/v3/api-docs"))
                        .uri("lb://ms04-donations"))
                .route("docs-ms05", r -> r
                        .path("/api-docs/ms05")
                        .filters(f -> f.setPath("/v3/api-docs"))
                        .uri("lb://ms05-recipes"))
                .route("docs-ms06", r -> r
                        .path("/api-docs/ms06")
                        .filters(f -> f.setPath("/v3/api-docs"))
                        .uri("lb://ms06-intelligence"))
                .build();
    }
}
