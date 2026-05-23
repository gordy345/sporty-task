package com.sporty.bet.service;

import com.sporty.bet.dto.EventOutcomeMessage;
import com.sporty.bet.dto.EventOutcomeRequest;
import com.sporty.bet.messaging.kafka.KafkaEventOutcomeProducer;
import org.springframework.stereotype.Service;

@Service
public class EventOutcomePublisher {

    private final KafkaEventOutcomeProducer kafkaEventOutcomeProducer;

    public EventOutcomePublisher(KafkaEventOutcomeProducer kafkaEventOutcomeProducer) {
        this.kafkaEventOutcomeProducer = kafkaEventOutcomeProducer;
    }

    public EventOutcomeMessage publish(EventOutcomeRequest request) {
        EventOutcomeMessage message = new EventOutcomeMessage(
                request.eventId(),
                request.eventName(),
                request.eventWinnerId()
        );
        kafkaEventOutcomeProducer.publish(message);
        return message;
    }
}
