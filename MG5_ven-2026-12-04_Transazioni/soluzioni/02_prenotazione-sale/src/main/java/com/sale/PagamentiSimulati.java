package com.sale;

import java.math.BigDecimal;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
class PagamentiSimulati implements Pagamenti {

    private static final Logger log = LoggerFactory.getLogger(PagamentiSimulati.class);

    @Override
    public void addebitaCaparra(String cliente, BigDecimal importo) {
        log.info("Caparra simulata di {} addebitata a {}", importo, cliente);
    }
}
