package com.sporty.bet.service;

import com.sporty.bet.domain.Bet;
import com.sporty.bet.dto.CreateBetRequest;

import java.util.List;
import java.util.Optional;

public interface BetService {

    List<Bet> findAll();

    Optional<Bet> findById(String betId);

    Bet create(CreateBetRequest request, String idempotencyKey);
}
