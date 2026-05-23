package com.sporty.bet.messaging.kafka;

import com.sporty.bet.dto.EventOutcomeMessage;
import com.sporty.bet.service.EventOutcomePublishException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
public class KafkaEventOutcomeProducer {

    private static final Logger log = LoggerFactory.getLogger(KafkaEventOutcomeProducer.class);

    private final KafkaTemplate<String, EventOutcomeMessage> kafkaTemplate;

    public KafkaEventOutcomeProducer(KafkaTemplate<String, EventOutcomeMessage> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publish(EventOutcomeMessage message) {
        try {
            kafkaTemplate.send(KafkaTopics.EVENT_OUTCOMES, message.eventId(), message)
                    .get(5, TimeUnit.SECONDS);
            log.info("Published event outcome eventId={} to topic={}",
                    message.eventId(), KafkaTopics.EVENT_OUTCOMES);
        } catch (Exception ex) {
            throw new EventOutcomePublishException("Failed to publish event outcome to Kafka", ex);
        }
    }
}
