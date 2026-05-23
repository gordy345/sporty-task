package com.sporty.bet.messaging.rocketmq;

import com.sporty.bet.service.BetSettlementConsumerService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class MockRocketMqSettlementConsumer {

    private static final Logger log = LoggerFactory.getLogger(MockRocketMqSettlementConsumer.class);

    private final MockRocketMqSettlementQueue queue;
    private final BetSettlementConsumerService settlementConsumerService;

    public MockRocketMqSettlementConsumer(
            MockRocketMqSettlementQueue queue,
            BetSettlementConsumerService settlementConsumerService
    ) {
        this.queue = queue;
        this.settlementConsumerService = settlementConsumerService;
    }

    @Scheduled(fixedDelayString = "${app.mock-rocketmq.poll-delay:250}")
    public void consume() {
        var messages = queue.drain();
        for (var message : messages) {
            log.info("Mock RocketMQ consume destination={} betId={}",
                    RocketMqSettlementProducer.DESTINATION, message.betId());
            try {
                settlementConsumerService.settle(message);
            } catch (RuntimeException ex) {
                log.error("Mock RocketMQ settlement failed betId={}", message.betId(), ex);
            }
        }
    }
}
