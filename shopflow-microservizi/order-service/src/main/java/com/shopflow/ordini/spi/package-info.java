/**
 * Porte in uscita di ordini verso il magazzino. In MG5 le implementava il modulo {@code magazzino}; dopo
 * l'estrazione (MG6) le implementano gli adattatori HTTP di {@code ordini.client}. La porta non cambia.
 */
@NamedInterface("spi")
package com.shopflow.ordini.spi;

import org.springframework.modulith.NamedInterface;
