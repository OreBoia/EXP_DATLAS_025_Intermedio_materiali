package com.anagrafica.cliente;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Service;

// Archivio in memoria: basta per l'esercizio, non serve un database
@Service
public class ClientiService {

    private final Map<Long, Cliente> clienti = new ConcurrentHashMap<>();
    private final AtomicLong sequenza = new AtomicLong(1);

    public ClientiService() {
        clienti.put(1L, new Cliente(1L, "Anna Rossi", "anna.rossi@example.com"));
    }

    public Optional<Cliente> trova(long id) {
        return Optional.ofNullable(clienti.get(id));
    }

    public Cliente crea(NuovoCliente nuovo) {
        long id = sequenza.incrementAndGet();
        Cliente cliente = new Cliente(id, nuovo.nome(), nuovo.email());
        clienti.put(id, cliente);
        return cliente;
    }
}
