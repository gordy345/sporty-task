package com.sporty.bet.controller;

import com.sporty.bet.dto.EventOutcomeMessage;
import com.sporty.bet.dto.EventOutcomeRequest;
import com.sporty.bet.service.EventOutcomePublishException;
import com.sporty.bet.service.EventOutcomePublisher;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/event-outcomes")
public class EventOutcomeController {

    private final EventOutcomePublisher eventOutcomePublisher;

    public EventOutcomeController(EventOutcomePublisher eventOutcomePublisher) {
        this.eventOutcomePublisher = eventOutcomePublisher;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public EventOutcomeMessage publish(@Valid @RequestBody EventOutcomeRequest request) {
        return eventOutcomePublisher.publish(request);
    }

    @ExceptionHandler(EventOutcomePublishException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public void handlePublishFailure() {
    }
}
