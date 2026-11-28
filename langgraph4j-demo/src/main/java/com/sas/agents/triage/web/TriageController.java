package com.sas.agents.triage.web;

import com.sas.agents.triage.state.TriageState;
import com.sas.agents.triage.persistence.TriagePersistenceService;
import com.sas.agents.triage.web.TriageDtos.TriageRequest;
import com.sas.agents.triage.web.TriageDtos.TriageResponse;
import com.sas.agents.triage.web.TriageDtos.ConversationResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.CompiledGraph;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.Map;
import java.util.Optional;

@Slf4j
@RestController
@RequiredArgsConstructor
public class TriageController {

    private final CompiledGraph<TriageState> triageGraph;
    private final TriagePersistenceService persistence;

    @PostMapping("/api/v1/support/triage")
    public TriageResponse triage(@Valid @RequestBody TriageRequest request) {
        String conversationId = persistence.conversationId(request.conversationId());
        java.util.List<String> history = persistence.history(conversationId);
        Map<String, Object> initialState = new java.util.HashMap<>();
        initialState.put(TriageState.KEY_INPUT, request.message());
        initialState.put(TriageState.KEY_CONVERSATION_ID, conversationId);
        initialState.put(TriageState.KEY_HISTORY, history);

        // invoke() runs the graph to completion (END reached) and returns the
        // final accumulated state — analogous to calling a @Transactional
        // service method and getting back the committed result.
        Optional<TriageState> finalState = triageGraph.invoke(initialState);

        TriageState result = finalState.orElseThrow(() ->
                new IllegalStateException("Graph completed without producing a final state"));

        TriageResponse response = new TriageResponse(
                conversationId,
                result.intent().map(Enum::name).orElse("UNKNOWN"),
                result.confidence(),
                result.resolution().orElse("No resolution produced."),
                result.escalated(),
                result.messages()
        );
        persistence.save(
                conversationId,
                request.message(),
                response.intent(),
                response.confidence(),
                response.resolution(),
                response.escalated(),
                response.trace()
        );
        return response;
    }

    @GetMapping("/api/v1/support/conversations/{conversationId}")
    public ConversationResponse conversation(@PathVariable String conversationId) {
        return persistence.find(conversationId)
                .map(conversation -> new ConversationResponse(
                        conversation.getId(),
                        conversation.getLastMessage(),
                        conversation.getIntent(),
                        conversation.getConfidence() == null ? 0.0 : conversation.getConfidence(),
                        conversation.getResolution(),
                        Boolean.TRUE.equals(conversation.getEscalated()),
                        conversation.getTrace()
                ))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Conversation not found"));
    }
}
