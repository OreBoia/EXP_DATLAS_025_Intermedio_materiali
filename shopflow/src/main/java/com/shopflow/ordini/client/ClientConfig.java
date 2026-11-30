package com.shopflow.ordini.client;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.service.registry.ImportHttpServices;

// Registra il client in un gruppo "magazzino": indirizzo e timeout in application.properties
// (spring.http.serviceclient.magazzino.*)
@Configuration
@ImportHttpServices(group = "magazzino", types = MagazzinoClient.class)
class ClientConfig {}
