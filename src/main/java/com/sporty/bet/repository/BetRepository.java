package com.sporty.bet.repository;

import com.sporty.bet.domain.Bet;
import com.sporty.bet.domain.SettlementResult;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface BetRepository {

    Bet create(String userId, String eventId, String eventMarketId, String eventWinnerId, long betAmountMinorUnits);

    Bet save(Bet bet);

    List<Bet> findAll();

    Optional<Bet> findById(String betId);

    List<Bet> findOpenByEventId(String eventId);

    Optional<Bet> settle(String betId, SettlementResult result, Instant settledAt);
}
