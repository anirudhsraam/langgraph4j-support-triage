package com.sas.agents.triage.persistence;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class TriagePersistenceService {
    private final TriageConversationRepository repository;

    public TriagePersistenceService(TriageConversationRepository repository) {
        this.repository = repository;
    }

    public String conversationId(String requestedId) {
        if (requestedId != null && !requestedId.isBlank()) {
            TriageConversation conversation = repository.findById(requestedId)
                    .orElseGet(() -> newConversation(requestedId));
            return conversation.getId();
        }
        return newConversation(UUID.randomUUID().toString()).getId();
    }

    private TriageConversation newConversation(String id) {
        TriageConversation conversation = new TriageConversation();
        conversation.setId(id);
        return repository.save(conversation);
    }

    public List<String> history(String conversationId) {
        return repository.findById(conversationId)
                .map(TriageConversation::getTrace)
                .orElseGet(List::of);
    }

    @Transactional
    public void save(String conversationId, String message, String intent,
                     double confidence, String resolution, boolean escalated,
                     List<String> trace) {
        TriageConversation conversation = repository.findById(conversationId)
                .orElseGet(() -> newConversation(conversationId));
        conversation.setLastMessage(message);
        conversation.setIntent(intent);
        conversation.setConfidence(confidence);
        conversation.setResolution(resolution);
        conversation.setEscalated(escalated);
        List<String> auditTrace = trace == null ? List.<String>of() : trace;
        conversation.setTrace(auditTrace);
        repository.save(conversation);
    }

    public Optional<TriageConversation> find(String conversationId) {
        return repository.findById(conversationId);
    }
}
