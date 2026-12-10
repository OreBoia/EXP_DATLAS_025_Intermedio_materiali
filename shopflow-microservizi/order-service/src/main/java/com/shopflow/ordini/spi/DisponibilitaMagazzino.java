package com.shopflow.ordini.spi;

// MG6 Avanzato: seconda porta, di SOLA LETTURA (quindi ripetibile senza rischi)
public interface DisponibilitaMagazzino {
    int disponibilita(String sku);
}
