package com.biglietteria;

import java.math.BigDecimal;

import org.springframework.stereotype.Component;

@Component
class ListinoFisso implements Listino {

    @Override
    public BigDecimal prezzo(Long concertoId, String acquirente) {
        return new BigDecimal("45.00");
    }
}
