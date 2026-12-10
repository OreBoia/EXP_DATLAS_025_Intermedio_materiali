package com.shopflow.ordini.client;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.restclient.autoconfigure.RestClientBuilderConfigurer;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

// MG6 Intermedio: client che chiama per NOME LOGICO. Costruito a mano, quindi le proprietà
// spring.http.serviceclient.* non si applicano: i timeout si impostano qui
@Configuration
class InventoryClientConfig {

    // Builder normale, quello "di tutti". Serve: se l'unico RestClient.Builder fosse quello @LoadBalanced, lo
    // userebbe anche il client Eureka per parlare col registro, cercando un servizio di nome "localhost"
    // ("No instances available for localhost") e il servizio non si registrerebbe mai
    @Bean
    @Primary
    RestClient.Builder restClientBuilder(RestClientBuilderConfigurer configurer) {
        return configurer.configure(RestClient.builder());
    }

    // Il configurer di Boot applica al builder le personalizzazioni standard, tra cui le osservazioni di
    // Micrometer. Con il solo RestClient.builder() il traceId NON arriverebbe a inventory-service
    @Bean
    @LoadBalanced
    RestClient.Builder loadBalancedRestClientBuilder(RestClientBuilderConfigurer configurer) {
        return configurer.configure(RestClient.builder());
    }

    @Bean
    InventoryClient inventoryClient(
            @LoadBalanced RestClient.Builder builder,
            @Value("${shopflow.inventory.connect-timeout:1s}") Duration connectTimeout,
            @Value("${shopflow.inventory.read-timeout:2s}") Duration readTimeout) {
        var factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(connectTimeout).build());
        factory.setReadTimeout(readTimeout);
        var restClient = builder.requestFactory(factory)
                .baseUrl("http://inventory-service")             // nome, non indirizzo
                .build();
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient))
                .build().createClient(InventoryClient.class);
    }
}
