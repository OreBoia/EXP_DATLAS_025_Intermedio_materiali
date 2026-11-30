package com.negozio.buoni.dominio;

import com.negozio.buoni.RegolaViolataException;
import java.math.BigDecimal;

// VALUE OBJECT: immutabile, definito dal valore, sempre valido
public record Importo(BigDecimal valore) {

    public Importo {
        if (valore == null) {
            throw new RegolaViolataException("l'importo è obbligatorio");
        }
        if (valore.signum() < 0) {
            throw new RegolaViolataException("l'importo non può essere negativo");
        }
        if (valore.stripTrailingZeros().scale() > 2) {
            throw new RegolaViolataException("l'importo ha al massimo due decimali");
        }
        valore = valore.setScale(2);        // così 10 e 10.00 sono uguali anche per equals
    }

    public static Importo di(String valore) {
        return new Importo(new BigDecimal(valore));
    }

    public boolean zero() {
        return valore.signum() == 0;
    }

    public boolean minoreDi(Importo altro) {
        return valore.compareTo(altro.valore) < 0;
    }

    public boolean maggioreDi(Importo altro) {
        return valore.compareTo(altro.valore) > 0;
    }

    public Importo meno(Importo altro) {
        return new Importo(valore.subtract(altro.valore));
    }
}
