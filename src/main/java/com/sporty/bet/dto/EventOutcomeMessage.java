package com.sporty.bet.dto;

public record EventOutcomeMessage(
        String eventId,
        String eventName,
        String eventWinnerId
) {
}
