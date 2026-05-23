package com.sporty.bet.domain;

import java.time.Instant;
import java.util.Objects;

public class Bet {

    private final String betId;
    private final String userId;
    private final String eventId;
    private final String eventMarketId;
    private final String eventWinnerId;
    private final long betAmountMinorUnits;
    private BetStatus status;
    private SettlementResult result;
    private Instant settledAt;

    public Bet(
            String betId,
            String userId,
            String eventId,
            String eventMarketId,
            String eventWinnerId,
            long betAmountMinorUnits,
            BetStatus status,
            SettlementResult result,
            Instant settledAt
    ) {
        this.betId = Objects.requireNonNull(betId, "betId must not be null");
        this.userId = Objects.requireNonNull(userId, "userId must not be null");
        this.eventId = Objects.requireNonNull(eventId, "eventId must not be null");
        this.eventMarketId = Objects.requireNonNull(eventMarketId, "eventMarketId must not be null");
        this.eventWinnerId = Objects.requireNonNull(eventWinnerId, "eventWinnerId must not be null");
        this.betAmountMinorUnits = betAmountMinorUnits;
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.result = result;
        this.settledAt = settledAt;
    }

    public String getBetId() {
        return betId;
    }

    public String getUserId() {
        return userId;
    }

    public String getEventId() {
        return eventId;
    }

    public String getEventMarketId() {
        return eventMarketId;
    }

    public String getEventWinnerId() {
        return eventWinnerId;
    }

    public long getBetAmountMinorUnits() {
        return betAmountMinorUnits;
    }

    public BetStatus getStatus() {
        return status;
    }

    public SettlementResult getResult() {
        return result;
    }

    public Instant getSettledAt() {
        return settledAt;
    }

    public synchronized void settle(SettlementResult result, Instant settledAt) {
        if (status == BetStatus.SETTLED) {
            return;
        }
        this.status = BetStatus.SETTLED;
        this.result = Objects.requireNonNull(result, "result must not be null");
        this.settledAt = Objects.requireNonNull(settledAt, "settledAt must not be null");
    }
}
