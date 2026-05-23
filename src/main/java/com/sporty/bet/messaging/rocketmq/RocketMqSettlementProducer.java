package com.sporty.bet.messaging.rocketmq;

import com.sporty.bet.dto.BetSettlementMessage;

public interface RocketMqSettlementProducer {

    String DESTINATION = "bet-settlements";

    void send(BetSettlementMessage message);
}
