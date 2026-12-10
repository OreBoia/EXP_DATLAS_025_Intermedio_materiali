package com.anagrafica.cliente;

import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/clienti")
public class ClientiController {

    private final ClientiService servizio;

    public ClientiController(ClientiService servizio) {
        this.servizio = servizio;
    }

    @GetMapping("/{id}")
    public ResponseEntity<Cliente> trova(@PathVariable long id) {
        return servizio.trova(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Cliente> crea(@RequestBody NuovoCliente nuovo) {
        Cliente creato = servizio.crea(nuovo);
        return ResponseEntity.created(URI.create("/clienti/" + creato.id())).body(creato);
    }
}
