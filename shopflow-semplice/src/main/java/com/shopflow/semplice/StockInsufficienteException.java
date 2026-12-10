package com.shopflow.semplice;

// 409: la giacenza non basta. Il sku arriva nella risposta come proprietà del problema
class StockInsufficienteException extends RuntimeException {

    private final String sku;

    StockInsufficienteException(String sku) {
        super("stock insufficiente per " + sku);
        this.sku = sku;
    }

    String sku() { return sku; }
}
