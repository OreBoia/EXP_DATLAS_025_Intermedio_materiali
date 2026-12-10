package com.shopflow.inventory;

// Copia propria del servizio: tra servizi non si condividono classi, il contratto è l'API HTTP
class StockInsufficienteException extends RuntimeException {

    StockInsufficienteException(String sku) {
        super("stock insufficiente per " + sku);
    }
}
