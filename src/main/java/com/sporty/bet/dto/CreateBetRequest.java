package com.sporty.bet.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record CreateBetRequest(
        @NotBlank String userId,
        @NotBlank String eventId,
        @NotBlank String eventMarketId,
        @NotBlank String eventWinnerId,
        @Positive long betAmountMinorUnits
) {
}
