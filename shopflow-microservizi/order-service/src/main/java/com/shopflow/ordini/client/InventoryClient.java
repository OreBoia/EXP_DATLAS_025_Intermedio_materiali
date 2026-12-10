package com.shopflow.ordini.client;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;

// MG6 Base: il contratto HTTP di inventory-service, descritto con un'interfaccia
@HttpExchange("/api/articoli")
interface InventoryClient {

    @PostExchange("/{sku}/scarico")
    void scarica(@PathVariable String sku, @RequestBody RichiestaScarico richiesta);

    @GetExchange("/{sku}/giacenza")
    Giacenza giacenza(@PathVariable String sku);

    record RichiestaScarico(int quantita) {}

    record Giacenza(int quantita) {}
}
