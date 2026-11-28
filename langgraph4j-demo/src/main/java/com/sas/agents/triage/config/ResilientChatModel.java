package com.sas.agents.triage.config;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.output.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class ResilientChatModel implements ChatLanguageModel {
    private static final Logger LOG = LoggerFactory.getLogger(ResilientChatModel.class);
    private final ChatLanguageModel delegate;

    public ResilientChatModel(ChatLanguageModel delegate) {
        this.delegate = delegate;
    }

    @Override
    public String generate(String prompt) {
        try {
            return delegate.generate(prompt);
        } catch (RuntimeException e) {
            LOG.error("Chat model unavailable; using deterministic fallback", e);
            if (prompt.startsWith("Classify the customer support message")) {
                return "INTENT: UNCLEAR | CONFIDENCE: 0.0";
            }
            return "We could not reach the automated support specialist. "
                    + "Please provide an account or order reference and any relevant error details.";
        }
    }

    @Override
    public Response<AiMessage> generate(List<ChatMessage> messages) {
        try {
            return delegate.generate(messages);
        } catch (RuntimeException e) {
            LOG.error("Chat model unavailable; using deterministic fallback", e);
            return Response.from(AiMessage.from(
                    "We could not reach the automated support specialist. "
                    + "Please provide an account or order reference and any relevant error details."));
        }
    }
}
