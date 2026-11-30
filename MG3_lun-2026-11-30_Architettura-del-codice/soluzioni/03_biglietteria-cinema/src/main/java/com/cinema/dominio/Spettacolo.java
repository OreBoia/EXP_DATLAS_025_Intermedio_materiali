package com.cinema.dominio;

import java.math.BigDecimal;

public record Spettacolo(Long id, String titolo, int postiTotali, BigDecimal prezzo) {
}
