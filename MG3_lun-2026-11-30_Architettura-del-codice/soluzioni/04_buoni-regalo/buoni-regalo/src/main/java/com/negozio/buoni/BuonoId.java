package com.negozio.buoni;

import java.util.UUID;

public record BuonoId(UUID valore) {

    public static BuonoId nuovo() {
        return new BuonoId(UUID.randomUUID());
    }
}
