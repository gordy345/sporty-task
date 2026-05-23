package com.sporty.bet.service;

import com.sporty.bet.domain.Bet;
import com.sporty.bet.domain.SettlementResult;
import com.sporty.bet.dto.BetSettlementMessage;
import com.sporty.bet.dto.EventOutcomeMessage;
import com.sporty.bet.messaging.rocketmq.RocketMqSettlementProducer;
import com.sporty.bet.repository.BetRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
public class BetSettlementService {

    private static final Logger log = LoggerFactory.getLogger(BetSettlementService.class);

    private final BetRepository betRepository;
    private final RocketMqSettlementProducer rocketMqSettlementProducer;
    private final ConcurrentMap<String, String> processedEventOutcomes = new ConcurrentHashMap<>();

    public BetSettlementService(
            BetRepository betRepository,
            RocketMqSettlementProducer rocketMqSettlementProducer
    ) {
        this.betRepository = betRepository;
        this.rocketMqSettlementProducer = rocketMqSettlementProducer;
    }

    public void handleOutcome(EventOutcomeMessage outcome) {
        if (isDuplicateOutcome(outcome)) {
            log.info("Skipping duplicate event outcome eventId={} winner={}",
                    outcome.eventId(), outcome.eventWinnerId());
            return;
        }

        var openBets = betRepository.findOpenByEventId(outcome.eventId());
        log.info("Found {} open bets for eventId={}", openBets.size(), outcome.eventId());

        for (Bet bet : openBets) {
            SettlementResult result = bet.getEventWinnerId().equals(outcome.eventWinnerId())
                    ? SettlementResult.WON
                    : SettlementResult.LOST;

            BetSettlementMessage settlement = new BetSettlementMessage(
                    bet.getBetId(),
                    bet.getUserId(),
                    bet.getEventId(),
                    bet.getBetAmountMinorUnits(),
                    bet.getEventWinnerId(),
                    outcome.eventWinnerId(),
                    result
            );
            rocketMqSettlementProducer.send(settlement);
        }
    }

    private boolean isDuplicateOutcome(EventOutcomeMessage outcome) {
        String previousWinnerId = processedEventOutcomes.putIfAbsent(outcome.eventId(), outcome.eventWinnerId());
        if (previousWinnerId == null) {
            return false;
        }
        if (!previousWinnerId.equals(outcome.eventWinnerId())) {
            throw new EventOutcomeConflictException("Event outcome already processed with a different winner");
        }
        return true;
    }
}
