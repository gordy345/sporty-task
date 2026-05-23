package com.sporty.bet.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.kafka.listener.auto-startup=false")
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class BetControllerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void listsSeededBets() throws Exception {
        mockMvc.perform(get("/api/v1/bets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].betId").value("bet-1001"))
                .andExpect(jsonPath("$[0].status").value("OPEN"));
    }

    @Test
    void createsOpenBet() throws Exception {
        mockMvc.perform(post("/api/v1/bets")
                        .header("Idempotency-Key", "create-bet-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": "user-9",
                                  "eventId": "event-9",
                                  "eventMarketId": "winner",
                                  "eventWinnerId": "team-z",
                                  "betAmountMinorUnits": 1250
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.betId").isNotEmpty())
                .andExpect(jsonPath("$.userId").value("user-9"))
                .andExpect(jsonPath("$.eventId").value("event-9"))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.result").doesNotExist())
                .andExpect(jsonPath("$.settledAt").doesNotExist());
    }

    @Test
    void rejectsInvalidBetAmount() throws Exception {
        mockMvc.perform(post("/api/v1/bets")
                        .header("Idempotency-Key", "create-bet-invalid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": "user-9",
                                  "eventId": "event-9",
                                  "eventMarketId": "winner",
                                  "eventWinnerId": "team-z",
                                  "betAmountMinorUnits": 0
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void reusesCreatedBetForSameIdempotencyKeyAndPayload() throws Exception {
        String payload = """
                {
                  "userId": "user-9",
                  "eventId": "event-9",
                  "eventMarketId": "winner",
                  "eventWinnerId": "team-z",
                  "betAmountMinorUnits": 1250
                }
                """;

        String firstResponse = mockMvc.perform(post("/api/v1/bets")
                        .header("Idempotency-Key", "create-bet-retry")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String retryResponse = mockMvc.perform(post("/api/v1/bets")
                        .header("Idempotency-Key", "create-bet-retry")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode first = objectMapper.readTree(firstResponse);
        JsonNode retry = objectMapper.readTree(retryResponse);
        org.assertj.core.api.Assertions.assertThat(retry.get("betId").asText())
                .isEqualTo(first.get("betId").asText());

        mockMvc.perform(get("/api/v1/bets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)));
    }

    @Test
    void rejectsSameIdempotencyKeyWithDifferentPayload() throws Exception {
        mockMvc.perform(post("/api/v1/bets")
                        .header("Idempotency-Key", "create-bet-conflict")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": "user-9",
                                  "eventId": "event-9",
                                  "eventMarketId": "winner",
                                  "eventWinnerId": "team-z",
                                  "betAmountMinorUnits": 1250
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/bets")
                        .header("Idempotency-Key", "create-bet-conflict")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": "user-9",
                                  "eventId": "event-9",
                                  "eventMarketId": "winner",
                                  "eventWinnerId": "team-y",
                                  "betAmountMinorUnits": 1250
                                }
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void rejectsCreateWithoutIdempotencyKey() throws Exception {
        mockMvc.perform(post("/api/v1/bets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": "user-9",
                                  "eventId": "event-9",
                                  "eventMarketId": "winner",
                                  "eventWinnerId": "team-z",
                                  "betAmountMinorUnits": 1250
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returnsNotFoundForUnknownBet() throws Exception {
        mockMvc.perform(get("/api/v1/bets/missing-bet"))
                .andExpect(status().isNotFound());
    }
}
