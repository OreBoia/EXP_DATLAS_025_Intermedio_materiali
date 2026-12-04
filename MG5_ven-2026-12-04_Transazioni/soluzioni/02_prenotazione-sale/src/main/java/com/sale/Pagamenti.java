package com.sale;

import java.math.BigDecimal;

public interface Pagamenti {

    void addebitaCaparra(String cliente, BigDecimal importo) throws CaparraRifiutataException;
}
