package com.sporty.bet.controller;

import com.sporty.bet.dto.EventOutcomeMessage;
import com.sporty.bet.messaging.kafka.KafkaEventOutcomeProducer;
import com.sporty.bet.service.EventOutcomePublishException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.kafka.listener.auto-startup=false")
@AutoConfigureMockMvc
class EventOutcomeControllerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CapturingEventOutcomeProducer capturingProducer;

    @Test
    void publishesEventOutcomeToKafkaProducer() throws Exception {
        mockMvc.perform(post("/api/v1/event-outcomes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "eventId": "event-1",
                                  "eventName": "Team A vs Team B",
                                  "eventWinnerId": "team-a"
                                }
                                """))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.eventId").value("event-1"))
                .andExpect(jsonPath("$.eventName").value("Team A vs Team B"))
                .andExpect(jsonPath("$.eventWinnerId").value("team-a"));

        assertThat(capturingProducer.messages())
                .containsExactly(new EventOutcomeMessage("event-1", "Team A vs Team B", "team-a"));
    }

    @Test
    void rejectsInvalidEventOutcomeRequest() throws Exception {
        mockMvc.perform(post("/api/v1/event-outcomes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "eventId": "",
                                  "eventName": "Team A vs Team B",
                                  "eventWinnerId": "team-a"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returnsServiceUnavailableWhenKafkaPublishFails() throws Exception {
        capturingProducer.failNext();

        mockMvc.perform(post("/api/v1/event-outcomes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "eventId": "event-1",
                                  "eventName": "Team A vs Team B",
                                  "eventWinnerId": "team-a"
                                }
                                """))
                .andExpect(status().isServiceUnavailable());
    }

    @TestConfiguration
    static class TestKafkaProducerConfig {

        @Bean
        @Primary
        CapturingEventOutcomeProducer capturingEventOutcomeProducer() {
            return new CapturingEventOutcomeProducer();
        }
    }

    static class CapturingEventOutcomeProducer extends KafkaEventOutcomeProducer {

        private final List<EventOutcomeMessage> messages = new ArrayList<>();
        private boolean failNext;

        CapturingEventOutcomeProducer() {
            super(null);
        }

        @Override
        public void publish(EventOutcomeMessage message) {
            if (failNext) {
                failNext = false;
                throw new EventOutcomePublishException("Kafka unavailable", new RuntimeException("test failure"));
            }
            messages.add(message);
        }

        List<EventOutcomeMessage> messages() {
            return messages;
        }

        void failNext() {
            failNext = true;
        }
    }
}
