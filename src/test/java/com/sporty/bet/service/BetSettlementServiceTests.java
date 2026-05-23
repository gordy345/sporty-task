package com.sporty.bet.service;

import com.sporty.bet.domain.BetStatus;
import com.sporty.bet.domain.SettlementResult;
import com.sporty.bet.dto.BetSettlementMessage;
import com.sporty.bet.dto.EventOutcomeMessage;
import com.sporty.bet.messaging.rocketmq.RocketMqSettlementProducer;
import com.sporty.bet.repository.InMemoryBetRepository;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.groups.Tuple.tuple;

class BetSettlementServiceTests {

    @Test
    void matchesOpenBetsAndSettlesWonAndLostResults() {
        InMemoryBetRepository repository = new InMemoryBetRepository();
        CapturingRocketMqProducer rocketMqProducer = new CapturingRocketMqProducer();
        BetSettlementService settlementService = new BetSettlementService(repository, rocketMqProducer);
        BetSettlementConsumerService consumerService = new BetSettlementConsumerService(repository);

        settlementService.handleOutcome(new EventOutcomeMessage("event-1", "Team A vs Team B", "team-a"));

        assertThat(rocketMqProducer.messages())
                .extracting(BetSettlementMessage::betId, BetSettlementMessage::result)
                .containsExactly(
                        tuple("bet-1001", SettlementResult.WON),
                        tuple("bet-1002", SettlementResult.LOST)
                );

        rocketMqProducer.messages().forEach(consumerService::settle);

        assertThat(repository.findById("bet-1001")).get()
                .satisfies(bet -> {
                    assertThat(bet.getStatus()).isEqualTo(BetStatus.SETTLED);
                    assertThat(bet.getResult()).isEqualTo(SettlementResult.WON);
                    assertThat(bet.getSettledAt()).isNotNull();
                });
        assertThat(repository.findById("bet-1002")).get()
                .satisfies(bet -> {
                    assertThat(bet.getStatus()).isEqualTo(BetStatus.SETTLED);
                    assertThat(bet.getResult()).isEqualTo(SettlementResult.LOST);
                    assertThat(bet.getSettledAt()).isNotNull();
                });
        assertThat(repository.findById("bet-1003")).get()
                .satisfies(bet -> assertThat(bet.getStatus()).isEqualTo(BetStatus.OPEN));
    }

    @Test
    void doesNotSendSettlementsWhenNoOpenBetsMatchOutcomeEvent() {
        InMemoryBetRepository repository = new InMemoryBetRepository();
        CapturingRocketMqProducer rocketMqProducer = new CapturingRocketMqProducer();
        BetSettlementService settlementService = new BetSettlementService(repository, rocketMqProducer);

        settlementService.handleOutcome(new EventOutcomeMessage("unknown-event", "Unknown Event", "team-a"));

        assertThat(rocketMqProducer.messages()).isEmpty();
    }

    @Test
    void skipsAlreadySettledBetsForTheSameEvent() {
        InMemoryBetRepository repository = new InMemoryBetRepository();
        repository.settle("bet-1001", SettlementResult.WON, java.time.Instant.now());
        CapturingRocketMqProducer rocketMqProducer = new CapturingRocketMqProducer();
        BetSettlementService settlementService = new BetSettlementService(repository, rocketMqProducer);

        settlementService.handleOutcome(new EventOutcomeMessage("event-1", "Team A vs Team B", "team-a"));

        assertThat(rocketMqProducer.messages())
                .extracting(BetSettlementMessage::betId, BetSettlementMessage::result)
                .containsExactly(tuple("bet-1002", SettlementResult.LOST));
    }

    @Test
    void skipsDuplicateKafkaOutcomeBeforeBetsAreSettled() {
        InMemoryBetRepository repository = new InMemoryBetRepository();
        CapturingRocketMqProducer rocketMqProducer = new CapturingRocketMqProducer();
        BetSettlementService settlementService = new BetSettlementService(repository, rocketMqProducer);
        EventOutcomeMessage outcome = new EventOutcomeMessage("event-1", "Team A vs Team B", "team-a");

        settlementService.handleOutcome(outcome);
        settlementService.handleOutcome(outcome);

        assertThat(rocketMqProducer.messages())
                .extracting(BetSettlementMessage::betId, BetSettlementMessage::result)
                .containsExactly(
                        tuple("bet-1001", SettlementResult.WON),
                        tuple("bet-1002", SettlementResult.LOST)
                );
    }

    @Test
    void rejectsConflictingKafkaOutcomeForAlreadyProcessedEvent() {
        InMemoryBetRepository repository = new InMemoryBetRepository();
        CapturingRocketMqProducer rocketMqProducer = new CapturingRocketMqProducer();
        BetSettlementService settlementService = new BetSettlementService(repository, rocketMqProducer);

        settlementService.handleOutcome(new EventOutcomeMessage("event-1", "Team A vs Team B", "team-a"));

        assertThatThrownBy(() -> settlementService.handleOutcome(
                new EventOutcomeMessage("event-1", "Team A vs Team B", "team-b")))
                .isInstanceOf(EventOutcomeConflictException.class);
    }

    @Test
    void duplicateRocketMqSettlementIsNoOp() {
        InMemoryBetRepository repository = new InMemoryBetRepository();
        BetSettlementConsumerService consumerService = new BetSettlementConsumerService(repository);
        BetSettlementMessage message = new BetSettlementMessage(
                "bet-1001", "user-1", "event-1", 2500, "team-a", "team-a", SettlementResult.WON);

        consumerService.settle(message);
        var firstSettledAt = repository.findById("bet-1001").orElseThrow().getSettledAt();
        consumerService.settle(message);

        assertThat(repository.findById("bet-1001")).get()
                .satisfies(bet -> {
                    assertThat(bet.getStatus()).isEqualTo(BetStatus.SETTLED);
                    assertThat(bet.getResult()).isEqualTo(SettlementResult.WON);
                    assertThat(bet.getSettledAt()).isEqualTo(firstSettledAt);
                });
    }

    @Test
    void rejectsConflictingRocketMqSettlementForAlreadySettledBet() {
        InMemoryBetRepository repository = new InMemoryBetRepository();
        BetSettlementConsumerService consumerService = new BetSettlementConsumerService(repository);
        consumerService.settle(new BetSettlementMessage(
                "bet-1001", "user-1", "event-1", 2500, "team-a", "team-a", SettlementResult.WON));

        assertThatThrownBy(() -> consumerService.settle(new BetSettlementMessage(
                "bet-1001", "user-1", "event-1", 2500, "team-a", "team-b", SettlementResult.LOST)))
                .isInstanceOf(SettlementConflictException.class);
    }

    private static final class CapturingRocketMqProducer implements RocketMqSettlementProducer {

        private final List<BetSettlementMessage> messages = new ArrayList<>();

        @Override
        public void send(BetSettlementMessage message) {
            messages.add(message);
        }

        List<BetSettlementMessage> messages() {
            return messages;
        }
    }
}
