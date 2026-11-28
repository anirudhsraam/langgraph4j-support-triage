package com.sas.agents.triage.node;

import com.sas.agents.triage.state.TriageState;
import com.sas.agents.triage.persistence.SupportLookupService;
import com.sas.agents.triage.persistence.SupportRecord;
import dev.langchain4j.model.chat.ChatLanguageModel;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.action.NodeAction;

import java.util.Map;

/**
 * Reusable handler node parameterized by a system-prompt persona, so each
 * intent lane (billing/technical/general) is one instance of this class
 * instead of three near-duplicate node classes — same rationale as a single
 * {@code @Service} bean parameterized by strategy rather than one subclass
 * per case.
 */
@Slf4j
public class SpecialistHandlerNode implements NodeAction<TriageState> {

    private final String lane;
    private final String systemPersona;
    private final ChatLanguageModel chatModel;
    private final SupportLookupService supportLookup;

    public SpecialistHandlerNode(String lane, String systemPersona, ChatLanguageModel chatModel) {
        this(lane, systemPersona, chatModel, null);
    }

    public SpecialistHandlerNode(String lane, String systemPersona, ChatLanguageModel chatModel,
                                 SupportLookupService supportLookup) {
        this.lane = lane;
        this.systemPersona = systemPersona;
        this.chatModel = chatModel;
        this.supportLookup = supportLookup;
    }

    @Override
    public Map<String, Object> apply(TriageState state) {
        log.info("Routing to {} specialist handler", lane);
        String history = state.history().isEmpty()
                ? ""
                : "\n\nPrior conversation turns:\n" + String.join("\n", state.history());
        String supportContext = "";
        if (supportLookup != null) {
            supportContext = supportLookup.lookup(state.input())
                    .map(record -> "\n\nVerified support record "
                            + record.getReference() + ": status=" + record.getStatus()
                            + "; " + record.getDetails())
                    .orElse("");
        }

        String prompt = """
                %s
                
                Customer message: "%s"
                %s
                %s

                Write a concise, actionable reply (3-5 sentences). If you need
                information you don't have (account ID, order number, error logs,
                etc.), ask for it explicitly instead of guessing.
                """.formatted(systemPersona, state.input(), history, supportContext);

        String reply = chatModel.generate(prompt);

        return Map.of(
                TriageState.KEY_RESOLUTION, reply,
                TriageState.KEY_MESSAGES, "[" + lane + "] " + reply
        );
    }
}
