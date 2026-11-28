package com.sas.agents.triage.web;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

public final class TriageDtos {

    private TriageDtos() {}

    public record TriageRequest(
            String conversationId,
            @NotBlank String message
    ) {}

    public record TriageResponse(
            String conversationId,
            String intent,
            double confidence,
            String resolution,
            boolean escalated,
            List<String> trace
    ) {}

    public record ConversationResponse(
            String conversationId,
            String lastMessage,
            String intent,
            double confidence,
            String resolution,
            boolean escalated,
            List<String> trace
    ) {}
}
