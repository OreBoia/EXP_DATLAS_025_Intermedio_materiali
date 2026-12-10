package com.shopflow.semplice;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

// Ogni test riparte con il database di prova pulito (DirtiesContext): gli scarichi di un test
// non devono influenzare il successivo
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class OrdiniApiTest {

    @Autowired MockMvc mvc;

    @Test
    void ordineValidoDa201EScaricaLaGiacenza() throws Exception {
        ordine("""
                {"idCliente": "C-1", "righe": [
                  {"sku": "ABC-1", "quantita": 2, "prezzo": {"importo": 10.00, "valuta": "EUR"}}]}
                """).andExpect(status().isCreated())
                .andExpect(jsonPath("$.valore").isNotEmpty());

        mvc.perform(get("/api/articoli/ABC-1/giacenza"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantita").value(98));
    }

    @Test
    void stockInsufficienteDa409ENessunoScaricoResta() throws Exception {
        // La prima riga basterebbe, la seconda no: tutto l'ordine deve tornare indietro
        ordine("""
                {"idCliente": "C-1", "righe": [
                  {"sku": "ABC-1", "quantita": 2, "prezzo": {"importo": 10.00, "valuta": "EUR"}},
                  {"sku": "ABC-2", "quantita": 999, "prezzo": {"importo": 5.00, "valuta": "EUR"}}]}
                """).andExpect(status().isConflict())
                .andExpect(jsonPath("$.sku").value("ABC-2"));

        mvc.perform(get("/api/articoli/ABC-1/giacenza"))
                .andExpect(jsonPath("$.quantita").value(100));
    }

    @Test
    void articoloSconosciutoNellOrdineDa400() throws Exception {
        ordine("""
                {"idCliente": "C-1", "righe": [
                  {"sku": "XYZ", "quantita": 1, "prezzo": {"importo": 1.00, "valuta": "EUR"}}]}
                """).andExpect(status().isBadRequest());
    }

    @Test
    void giacenzaDiArticoloSconosciutoDa404() throws Exception {
        mvc.perform(get("/api/articoli/XYZ/giacenza")).andExpect(status().isNotFound());
    }

    @Test
    void richiestaSenzaRigheDa400() throws Exception {
        ordine("""
                {"idCliente": "C-1", "righe": []}
                """).andExpect(status().isBadRequest());
    }

    private ResultActions ordine(String json) throws Exception {
        return mvc.perform(post("/api/ordini")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }
}
