package com.sporty.bet.messaging.rocketmq;

import com.sporty.bet.dto.BetSettlementMessage;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

@Component
class MockRocketMqSettlementQueue {

    private final BlockingQueue<BetSettlementMessage> queue = new LinkedBlockingQueue<>();

    void add(BetSettlementMessage message) {
        queue.add(message);
    }

    List<BetSettlementMessage> drain() {
        List<BetSettlementMessage> messages = new ArrayList<>();
        queue.drainTo(messages);
        return messages;
    }
}
