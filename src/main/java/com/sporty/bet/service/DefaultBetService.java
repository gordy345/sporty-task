package com.sporty.bet.service;

import com.sporty.bet.domain.Bet;
import com.sporty.bet.dto.CreateBetRequest;
import com.sporty.bet.repository.BetRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
public class DefaultBetService implements BetService {

    private final BetRepository betRepository;
    private final ConcurrentMap<String, IdempotentBetCreation> idempotentCreations = new ConcurrentHashMap<>();

    public DefaultBetService(BetRepository betRepository) {
        this.betRepository = betRepository;
    }

    @Override
    public List<Bet> findAll() {
        return betRepository.findAll();
    }

    @Override
    public Optional<Bet> findById(String betId) {
        return betRepository.findById(betId);
    }

    @Override
    public Bet create(CreateBetRequest request, String idempotencyKey) {
        String normalizedKey = normalizeIdempotencyKey(idempotencyKey);
        IdempotencyFingerprint fingerprint = IdempotencyFingerprint.from(request);
        IdempotentBetCreation creation = idempotentCreations.compute(normalizedKey, (key, existing) -> {
            if (existing != null) {
                if (!existing.fingerprint().equals(fingerprint)) {
                    throw new IdempotencyConflictException("Idempotency-Key was already used with a different payload");
                }
                return existing;
            }

            Bet bet = betRepository.create(
                    request.userId(),
                    request.eventId(),
                    request.eventMarketId(),
                    request.eventWinnerId(),
                    request.betAmountMinorUnits()
            );
            return new IdempotentBetCreation(fingerprint, bet);
        });
        return creation.bet();
    }

    private String normalizeIdempotencyKey(String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new IllegalArgumentException("Idempotency-Key must not be blank");
        }
        return idempotencyKey.trim();
    }

    private record IdempotentBetCreation(IdempotencyFingerprint fingerprint, Bet bet) {
    }

    private record IdempotencyFingerprint(
            String userId,
            String eventId,
            String eventMarketId,
            String eventWinnerId,
            long betAmountMinorUnits
    ) {
        static IdempotencyFingerprint from(CreateBetRequest request) {
            return new IdempotencyFingerprint(
                    request.userId(),
                    request.eventId(),
                    request.eventMarketId(),
                    request.eventWinnerId(),
                    request.betAmountMinorUnits()
            );
        }
    }
}
