package com.sporty.bet.service;

import com.sporty.bet.domain.BetStatus;
import com.sporty.bet.dto.BetSettlementMessage;
import com.sporty.bet.repository.BetRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class BetSettlementConsumerService {

    private static final Logger log = LoggerFactory.getLogger(BetSettlementConsumerService.class);

    private final BetRepository betRepository;

    public BetSettlementConsumerService(BetRepository betRepository) {
        this.betRepository = betRepository;
    }

    public void settle(BetSettlementMessage message) {
        var existingBet = betRepository.findById(message.betId());
        if (existingBet.isEmpty()) {
            log.warn("Settlement ignored because betId={} does not exist", message.betId());
            return;
        }

        var existing = existingBet.get();
        if (existing.getStatus() == BetStatus.SETTLED) {
            if (existing.getResult() != message.result()) {
                throw new SettlementConflictException("Bet is already settled with a different result");
            }
            log.info("Skipping duplicate settlement betId={} result={}", existing.getBetId(), existing.getResult());
            return;
        }

        betRepository.settle(message.betId(), message.result(), Instant.now())
                .ifPresentOrElse(
                        bet -> log.info("Settled betId={} result={}", bet.getBetId(), bet.getResult()),
                        () -> log.warn("Settlement ignored because betId={} does not exist", message.betId())
                );
    }
}
