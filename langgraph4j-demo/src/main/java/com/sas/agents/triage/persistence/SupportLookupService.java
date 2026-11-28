package com.sas.agents.triage.persistence;

import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class SupportLookupService {
    private static final Pattern REFERENCE_PATTERN =
            Pattern.compile("(?i)\\b(?:order|account|request)[\\s:#-]*([A-Z0-9][A-Z0-9_-]{2,})");

    private final SupportRecordRepository repository;

    public SupportLookupService(SupportRecordRepository repository) {
        this.repository = repository;
    }

    @PostConstruct
    void seedDemoRecords() {
        if (repository.count() == 0) {
            repository.save(new SupportRecord(
                    "ORD-1001", "refund_pending",
                    "A duplicate charge review is pending; no customer credentials are stored in the service."));
            repository.save(new SupportRecord(
                    "ACC-2002", "account_verification_required",
                    "Account ownership must be verified before account-specific changes can be made."));
        }
    }

    public Optional<SupportRecord> lookup(String message) {
        Matcher matcher = REFERENCE_PATTERN.matcher(message);
        if (!matcher.find()) {
            return Optional.empty();
        }
        return repository.findById(matcher.group(1).toUpperCase());
    }
}
