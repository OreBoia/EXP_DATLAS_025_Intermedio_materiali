package com.shopflow.inventory;

class ArticoloSconosciutoException extends RuntimeException {

    ArticoloSconosciutoException(String sku) {
        super("articolo sconosciuto: " + sku);
    }
}
