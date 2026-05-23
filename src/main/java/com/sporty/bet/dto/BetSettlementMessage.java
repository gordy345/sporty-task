package com.sporty.bet.dto;

import com.sporty.bet.domain.SettlementResult;

public record BetSettlementMessage(
        String betId,
        String userId,
        String eventId,
        long betAmountMinorUnits,
        String predictedWinnerId,
        String actualWinnerId,
        SettlementResult result
) {
}
