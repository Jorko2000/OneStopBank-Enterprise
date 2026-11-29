package com.onestopbank.ledger.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.onestopbank.ledger.domain.OutboxEvent;
import com.onestopbank.ledger.repository.OutboxEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "outbox.publisher.enabled", havingValue = "true", matchIfMissing = true)
public class OutboxPublisher {
    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);
    private static final String TOPIC = "banking.transaction.events";

    private final OutboxEventRepository repository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public OutboxPublisher(OutboxEventRepository repository,
                           KafkaTemplate<String, String> kafkaTemplate,
                           ObjectMapper objectMapper) {
        this.repository = repository;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    @Scheduled(fixedDelayString = "${outbox.publisher.delay-ms:1000}")
    public void publishPending() {
        for (OutboxEvent event : loadPending()) {
            try {
                // The key preserves per-aggregate ordering within a Kafka partition.
                kafkaTemplate.send(TOPIC, event.getAggregateId(), event.getPayload()).get();
                markPublished(event.getId());
            } catch (Exception exception) {
                markFailedAttempt(event.getId());
                log.warn("Outbox publish failed for event {}: {}", event.getId(),
                        exception.getMessage());
            }
        }
    }

    @Transactional(readOnly = true)
    protected java.util.List<OutboxEvent> loadPending() {
        return repository.findTop100ByStatusOrderByCreatedAtAsc("PENDING");
    }

    @Transactional
    protected void markPublished(java.util.UUID id) {
        repository.findById(id).ifPresent(event -> { event.markPublished(); repository.save(event); });
    }

    @Transactional
    protected void markFailedAttempt(java.util.UUID id) {
        repository.findById(id).ifPresent(event -> { event.markAttempted(); repository.save(event); });
    }
}
