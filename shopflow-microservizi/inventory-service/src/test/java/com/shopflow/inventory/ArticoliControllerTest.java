package com.shopflow.inventory;

import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

// MG6: il contratto lato server (percorsi e codici che order-service si aspetta)
@WebMvcTest(ArticoliController.class)
class ArticoliControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean ScaricoConRetry scarico;
    @MockitoBean ArticoloJpaRepository articoli;

    @Test
    void scaricoRiuscitoDa204() throws Exception {
        scarica(2).andExpect(status().isNoContent());
    }

    @Test
    void stockInsufficienteDa409() throws Exception {
        willThrow(new StockInsufficienteException("ABC-1")).given(scarico).scarica("ABC-1", 2);
        scarica(2).andExpect(status().isConflict());
    }

    @Test
    void articoloSconosciutoDa404() throws Exception {
        willThrow(new ArticoloSconosciutoException("ABC-1")).given(scarico).scarica("ABC-1", 2);
        scarica(2).andExpect(status().isNotFound());
        given(articoli.findById("XYZ")).willReturn(Optional.empty());
        mockMvc.perform(get("/api/articoli/XYZ/giacenza")).andExpect(status().isNotFound());
    }

    @Test
    void tentativiSulLockEsauritiDanno503() throws Exception {
        willThrow(new ObjectOptimisticLockingFailureException(ArticoloEntity.class, "ABC-1"))
                .given(scarico).scarica("ABC-1", 2);
        scarica(2).andExpect(status().isServiceUnavailable());
    }

    @Test
    void quantitaNonPositivaDa400() throws Exception {
        scarica(-5).andExpect(status().isBadRequest());
        verifyNoInteractions(scarico);
    }

    @Test
    void giacenza() throws Exception {
        given(articoli.findById("ABC-1")).willReturn(Optional.of(new ArticoloEntity("ABC-1", "Tazza", 7)));
        mockMvc.perform(get("/api/articoli/ABC-1/giacenza"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantita").value(7));
    }

    private ResultActions scarica(int quantita) throws Exception {
        return mockMvc.perform(post("/api/articoli/ABC-1/scarico")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"quantita\":" + quantita + "}"));
    }
}
