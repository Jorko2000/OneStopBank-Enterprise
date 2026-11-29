package com.onestopbank.transaction.application;

import com.onestopbank.transaction.domain.RiskDecisionOutbox;
import com.onestopbank.transaction.repository.RiskDecisionOutboxRepository;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;

@Component
public class RiskOutboxPublisher {
    private static final Logger log = LoggerFactory.getLogger(RiskOutboxPublisher.class);
    private final RiskDecisionOutboxRepository repository;
    private final KafkaTemplate<String, String> kafka;
    private final MeterRegistry metrics;
    private final String topic;

    public RiskOutboxPublisher(RiskDecisionOutboxRepository repository,
                               KafkaTemplate<String, String> kafka,
                               MeterRegistry metrics,
                               @Value("${app.risk-events.topic:banking.fraud.risk-decisions}") String topic) {
        this.repository = repository;
        this.kafka = kafka;
        this.metrics = metrics;
        this.topic = topic;
    }

    @Scheduled(fixedDelayString = "${app.risk-events.publish-delay-ms:1000}")
    @Transactional
    public void publishPending() {
        var batch = repository.findTop50ByStatusAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
                "PENDING", Instant.now());
        for (RiskDecisionOutbox event : batch) {
            try {
                kafka.send(topic, event.getAggregateId().toString(), event.getPayload()).get();
                event.published();
                metrics.counter("onestopbank_risk_outbox_published_total").increment();
            } catch (Exception ex) {
                event.failed(ex.getMessage());
                metrics.counter("onestopbank_risk_outbox_publish_failures_total").increment();
                log.warn("Risk event publish failed: eventId={}, attempts={}", event.getId(), event.getAttempts());
            }
        }
        repository.saveAll(batch);
    }
}
