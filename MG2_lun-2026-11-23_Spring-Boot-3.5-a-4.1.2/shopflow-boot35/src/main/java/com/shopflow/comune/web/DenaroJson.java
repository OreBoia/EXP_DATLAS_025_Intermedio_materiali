package com.shopflow.comune.web;

import com.shopflow.comune.Denaro;
import java.math.BigDecimal;
import java.util.Currency;
import org.springframework.boot.jackson.JacksonComponent;
import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;

// Formato JSON di Denaro deciso a mano: {"importo": 25.50, "valuta": "EUR"}.
// @JacksonComponent (ex @JsonComponent) registra serializzatore e deserializzatore nel mapper di Boot 4 (Jackson 3)
@JacksonComponent
public class DenaroJson {

    public static class Serializzatore extends ValueSerializer<Denaro> {
        @Override
        public void serialize(Denaro denaro, JsonGenerator generatore, SerializationContext contesto) {
            generatore.writeStartObject();
            generatore.writeNumberProperty("importo", denaro.importo());
            generatore.writeStringProperty("valuta", denaro.valuta().getCurrencyCode());
            generatore.writeEndObject();
        }
    }

    public static class Deserializzatore extends ValueDeserializer<Denaro> {
        @Override
        public Denaro deserialize(JsonParser parser, DeserializationContext contesto) {
            JsonNode nodo = parser.readValueAsTree();
            if (!nodo.hasNonNull("importo") || !nodo.hasNonNull("valuta"))
                return contesto.reportInputMismatch(Denaro.class, "importo e valuta sono obbligatori");
            return new Denaro(new BigDecimal(nodo.get("importo").asString()),
                    Currency.getInstance(nodo.get("valuta").asString()));
        }
    }
}
