package com.alertanorte.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class AlertaNorteApiTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String loginAsAdmin() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/admin-login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"pin\":\"2026\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.role").value("VERIFICADOR_OFICIAL"))
            .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    @Test
    void healthAndSeededDataWorkEndToEnd() throws Exception {
        mockMvc.perform(get("/api/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.ok").value(true))
            .andExpect(jsonPath("$.stack").value("java-spring-boot"));

        mockMvc.perform(get("/api/incidents"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items", hasSize(7)));

        mockMvc.perform(get("/api/incidents").param("severity", "CRITICA"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items", hasSize(3)));

        mockMvc.perform(get("/api/incidents/1/comments"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items", hasSize(2)));

        mockMvc.perform(get("/api/help-posts"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items", hasSize(8)));
    }

    @Test
    void incidentCreateIdempotencyConfirmAndAdminValidationFlow() throws Exception {
        String createBody = """
            {
              "client_uuid": "java-test-uuid-001",
              "type": "INUNDACION",
              "severity": "MEDIA",
              "zone": "Trujillo - Av. España",
              "description": "Aniego de prueba en intersección principal.",
              "latitude": -8.1118,
              "longitude": -79.0287
            }
            """;

        mockMvc.perform(post("/api/incidents")
                .contentType(MediaType.APPLICATION_JSON)
                .content(createBody))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.deduplicated").value(false));

        mockMvc.perform(post("/api/incidents")
                .contentType(MediaType.APPLICATION_JSON)
                .content(createBody))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.deduplicated").value(true));

        // Otro vecino reporta el mismo huaico a ~35 metros de El Porvenir (#1, que tiene 2/3):
        // debe fusionarse en vez de duplicar pin, subir a 3/3 y auto-confirmar
        String nearbyMergeBody = """
            {
              "client_uuid": "neighbor-merge-uuid-01",
              "type": "HUAICO",
              "severity": "CRITICA",
              "zone": "El Porvenir - Hipólito Unanue cdra. 3",
              "description": "Confirmo el lodo bajando fuerte por la misma quebrada.",
              "latitude": -8.0814,
              "longitude": -78.9987
            }
            """;

        mockMvc.perform(post("/api/incidents")
                .contentType(MediaType.APPLICATION_JSON)
                .content(nearbyMergeBody))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.merged").value(true))
            .andExpect(jsonPath("$.item.id").value(1))
            .andExpect(jsonPath("$.item.confirmations_count").value(3))
            .andExpect(jsonPath("$.item.status").value("CONFIRMADO"))
            .andExpect(jsonPath("$.item.auto_confirmed").value(true));

        // Sin token admin debe rechazar cambio oficial
        mockMvc.perform(patch("/api/incidents/1/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"ATENDIDO\"}"))
            .andExpect(status().isUnauthorized());

        // Login con PIN incorrecto falla
        mockMvc.perform(post("/api/auth/admin-login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"pin\":\"0000\"}"))
            .andExpect(status().isUnauthorized());

        String adminToken = loginAsAdmin();

        mockMvc.perform(patch("/api/incidents/1/status")
                .header("X-Admin-Token", adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"VERIFICADO_OFICIAL\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.item.status").value("VERIFICADO_OFICIAL"));

        mockMvc.perform(post("/api/incidents/1/comments")
                .header("X-Admin-Token", adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"client_uuid\":\"c-admin-1\",\"author_name\":\"COER Trujillo\",\"content\":\"Cuadrilla municipal en camino.\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.item.author_role").value("AUTORIDAD"));
    }

    @Test
    void helpPostsClaimConcurrencyAndOutboxSyncWork() throws Exception {
        // Primer voluntario toma el pedido #1 -> 200 OK
        mockMvc.perform(post("/api/help-posts/1/claim")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"volunteer_name\":\"Mateo León\",\"volunteer_phone\":\"949555111\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.item.status").value("EN_COORDINACION"));

        // Segundo voluntario intenta tomar el mismo pedido -> 409 Conflict
        mockMvc.perform(post("/api/help-posts/1/claim")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"volunteer_name\":\"Sofía Vega\",\"volunteer_phone\":\"949555222\"}"))
            .andExpect(status().isConflict());

        // Outbox batch con acciones válidas + 1 conflicto
        String outboxBody = """
            {
              "actions": [
                {
                  "action_uuid": "outbox-comment-1",
                  "action_type": "CREATE_COMMENT",
                  "payload": {
                    "incident_id": 2,
                    "author_name": "Vecino Larco",
                    "content": "Agua bajando lentamente."
                  }
                },
                {
                  "action_uuid": "outbox-help-1",
                  "action_type": "CREATE_HELP_POST",
                  "payload": {
                    "post_type": "OFERTA",
                    "category": "INSUMOS",
                    "title": "Donación de 10 bidones de agua",
                    "description": "Listos para entregar en Urb. San Andrés.",
                    "zone": "Trujillo - San Andrés",
                    "contact_name": "Andrea Paz",
                    "contact_phone": "948333444"
                  }
                },
                {
                  "action_uuid": "outbox-claim-conflict",
                  "action_type": "CLAIM_HELP_POST",
                  "payload": {
                    "post_id": 1,
                    "volunteer_name": "Voluntario Offline",
                    "volunteer_phone": "949000999"
                  }
                }
              ]
            }
            """;

        mockMvc.perform(post("/api/sync/outbox")
                .contentType(MediaType.APPLICATION_JSON)
                .content(outboxBody))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.results[0].status").value("SYNCED"))
            .andExpect(jsonPath("$.results[1].status").value("SYNCED"))
            .andExpect(jsonPath("$.results[2].status").value("CONFLICT"))
            .andExpect(jsonPath("$.results[2].http_status").value(409));

        // Cambiar estado manual en help-posts requiere token de autoridad
        mockMvc.perform(patch("/api/help-posts/1/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"ATENDIDO\"}"))
            .andExpect(status().isUnauthorized());

        String adminToken = loginAsAdmin();
        mockMvc.perform(patch("/api/help-posts/1/status")
                .header("X-Admin-Token", adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"ATENDIDO\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.item.status").value("ATENDIDO"));
    }

    @Test
    void officialDataAiAndHealthResourcesWork() throws Exception {
        mockMvc.perform(get("/api/official-data/overview"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.weather_forecast.source").exists())
            .andExpect(jsonPath("$.risk_zones", hasSize(3)))
            .andExpect(jsonPath("$.evacuation_routes", hasSize(2)))
            .andExpect(jsonPath("$.shelters", hasSize(4)))
            .andExpect(jsonPath("$.health_facilities", hasSize(8)))
            .andExpect(jsonPath("$.sources", hasSize(5)));

        mockMvc.perform(post("/api/ai/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"message\":\"Que hago si hay huaico en El Porvenir?\",\"district\":\"El Porvenir\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.reply").isNotEmpty())
            .andExpect(jsonPath("$.emergency_numbers", hasSize(5)));

        mockMvc.perform(post("/api/ai/triage")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"description\":\"Baja lodo y piedras por la quebrada entrando a viviendas con adultos mayores\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.suggested_type").value("HUAICO"))
            .andExpect(jsonPath("$.suggested_severity").value("CRITICA"));

        mockMvc.perform(get("/api/health-resources"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items", hasSize(8)))
            .andExpect(jsonPath("$.disclaimer").isNotEmpty());

        String newMedBody = """
            {
              "name": "Alcohol Medicinal 70% 500ml",
              "category": "BOTIQUIN",
              "pharmacy_name": "Centro de Salud Jerusalén",
              "district": "La Esperanza",
              "address": "Av. Indoamérica cdra. 4",
              "reference_price_pen": 5.50,
              "stock_status": "DISPONIBLE",
              "requires_prescription": false,
              "delivery_available": false,
              "contact_phone": "949777888",
              "source_citation": "MINSA / GERESA La Libertad"
            }
            """;

        // Sin token admin debe rechazar crear medicina
        mockMvc.perform(post("/api/health-resources")
                .contentType(MediaType.APPLICATION_JSON)
                .content(newMedBody))
            .andExpect(status().isUnauthorized());

        String adminToken = loginAsAdmin();

        MvcResult createdMedRes = mockMvc.perform(post("/api/health-resources")
                .header("X-Admin-Token", adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(newMedBody))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.item.name").value("Alcohol Medicinal 70% 500ml"))
            .andReturn();

        Long createdMedId = objectMapper.readTree(createdMedRes.getResponse().getContentAsString())
            .get("item").get("id").asLong();

        String updateMedBody = newMedBody.replace("DISPONIBLE", "AGOTADO");
        mockMvc.perform(put("/api/health-resources/" + createdMedId)
                .header("X-Admin-Token", adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(updateMedBody))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.item.stock_status").value("AGOTADO"));

        mockMvc.perform(delete("/api/health-resources/" + createdMedId)
                .header("X-Admin-Token", adminToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.deleted").value(true));
    }
}
