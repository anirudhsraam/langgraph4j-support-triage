package com.sas.agents.triage.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TriageConversationRepository extends JpaRepository<TriageConversation, String> {
}
