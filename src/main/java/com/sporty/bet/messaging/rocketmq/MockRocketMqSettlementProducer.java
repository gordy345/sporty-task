package com.sporty.bet.messaging.rocketmq;

import com.sporty.bet.dto.BetSettlementMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class MockRocketMqSettlementProducer implements RocketMqSettlementProducer {

    private static final Logger log = LoggerFactory.getLogger(MockRocketMqSettlementProducer.class);

    private final MockRocketMqSettlementQueue queue;

    public MockRocketMqSettlementProducer(MockRocketMqSettlementQueue queue) {
        this.queue = queue;
    }

    @Override
    public void send(BetSettlementMessage message) {
        log.info("Mock RocketMQ send destination={} payload={}", DESTINATION, message);
        queue.add(message);
    }
}
