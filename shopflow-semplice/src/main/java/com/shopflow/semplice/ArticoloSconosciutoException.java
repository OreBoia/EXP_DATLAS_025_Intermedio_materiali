package com.shopflow.semplice;

// 404 su GET della giacenza di un articolo che non esiste
class ArticoloSconosciutoException extends RuntimeException {

    ArticoloSconosciutoException(String sku) {
        super("articolo sconosciuto: " + sku);
    }
}
