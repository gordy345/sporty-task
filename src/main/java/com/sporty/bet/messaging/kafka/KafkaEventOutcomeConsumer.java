package com.sporty.bet.messaging.kafka;

import com.sporty.bet.dto.EventOutcomeMessage;
import com.sporty.bet.service.BetSettlementService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class KafkaEventOutcomeConsumer {

    private static final Logger log = LoggerFactory.getLogger(KafkaEventOutcomeConsumer.class);

    private final BetSettlementService betSettlementService;

    public KafkaEventOutcomeConsumer(BetSettlementService betSettlementService) {
        this.betSettlementService = betSettlementService;
    }

    @KafkaListener(topics = KafkaTopics.EVENT_OUTCOMES)
    public void consume(EventOutcomeMessage message) {
        log.info("Received event outcome from Kafka eventId={} winner={}",
                message.eventId(), message.eventWinnerId());
        betSettlementService.handleOutcome(message);
    }
}
