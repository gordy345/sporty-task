package com.sporty.bet.repository;

import com.sporty.bet.domain.Bet;
import com.sporty.bet.domain.BetStatus;
import com.sporty.bet.domain.SettlementResult;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Repository
public class InMemoryBetRepository implements BetRepository {

    private final ConcurrentMap<String, Bet> bets = new ConcurrentHashMap<>();

    public InMemoryBetRepository() {
        save(new Bet("bet-1001", "user-1", "event-1", "winner", "team-a",
                2500, BetStatus.OPEN, null, null));
        save(new Bet("bet-1002", "user-2", "event-1", "winner", "team-b",
                4000, BetStatus.OPEN, null, null));
        save(new Bet("bet-1003", "user-3", "event-2", "winner", "team-c",
                1550, BetStatus.OPEN, null, null));
    }

    @Override
    public Bet create(String userId, String eventId, String eventMarketId, String eventWinnerId, long betAmountMinorUnits) {
        Bet bet = new Bet(UUID.randomUUID().toString(), userId, eventId, eventMarketId, eventWinnerId,
                betAmountMinorUnits, BetStatus.OPEN, null, null);
        save(bet);
        return bet;
    }

    @Override
    public Bet save(Bet bet) {
        bets.put(bet.getBetId(), bet);
        return bet;
    }

    @Override
    public List<Bet> findAll() {
        return bets.values().stream()
                .sorted(Comparator.comparing(Bet::getBetId))
                .toList();
    }

    @Override
    public Optional<Bet> findById(String betId) {
        return Optional.ofNullable(bets.get(betId));
    }

    @Override
    public List<Bet> findOpenByEventId(String eventId) {
        return bets.values().stream()
                .filter(bet -> bet.getStatus() == BetStatus.OPEN)
                .filter(bet -> bet.getEventId().equals(eventId))
                .sorted(Comparator.comparing(Bet::getBetId))
                .toList();
    }

    @Override
    public Optional<Bet> settle(String betId, SettlementResult result, Instant settledAt) {
        Bet bet = bets.get(betId);
        if (bet == null) {
            return Optional.empty();
        }
        bet.settle(result, settledAt);
        return Optional.of(bet);
    }
}
