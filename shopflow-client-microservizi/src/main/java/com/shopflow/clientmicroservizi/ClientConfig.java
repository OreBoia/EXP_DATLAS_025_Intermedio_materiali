package com.shopflow.clientmicroservizi;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.restclient.autoconfigure.RestClientBuilderConfigurer;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
class ClientConfig {

    // Builder normale, quello "di tutti". Se l'unico builder fosse @LoadBalanced, lo userebbe anche il client
    // Eureka per parlare col registro, che non si trova con il nome "localhost" (vedi shopflow-microservizi)
    @Bean
    @Primary
    RestClient.Builder restClientBuilder(RestClientBuilderConfigurer configurer) {
        return configurer.configure(RestClient.builder());
    }

    // Builder che risolve i nomi logici (order-service, inventory-service) tramite il registro Eureka
    @Bean
    @LoadBalanced
    RestClient.Builder loadBalancedRestClientBuilder(RestClientBuilderConfigurer configurer) {
        return configurer.configure(RestClient.builder());
    }

    @Bean
    @Qualifier("ordini")
    RestClient ordiniClient(@LoadBalanced RestClient.Builder builder,
                            @Value("${shopflow.timeout.lettura:2s}") Duration lettura) {
        return costruisci(builder, "http://order-service", lettura);
    }

    @Bean
    @Qualifier("magazzino")
    RestClient magazzinoClient(@LoadBalanced RestClient.Builder builder,
                               @Value("${shopflow.timeout.lettura:2s}") Duration lettura) {
        return costruisci(builder, "http://inventory-service", lettura);
    }

    private static RestClient costruisci(RestClient.Builder builder, String url, Duration lettura) {
        var factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(1)).build());
        factory.setReadTimeout(lettura);
        return builder.requestFactory(factory).baseUrl(url).build();
    }
}
