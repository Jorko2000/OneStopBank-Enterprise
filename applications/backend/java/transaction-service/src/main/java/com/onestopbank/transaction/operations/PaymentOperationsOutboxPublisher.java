package com.onestopbank.transaction.operations;

import java.util.List;
import java.util.Map;
import java.nio.charset.StandardCharsets;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.internals.RecordHeader;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/** Publishes committed operational replay commands. Consumers must deduplicate by eventId. */
@Component
public class PaymentOperationsOutboxPublisher {
    private final JdbcTemplate jdbc;
    private final KafkaTemplate<String,String> kafka;
    private final TransactionTemplate transactions;
    private final String topic;
    private final String workerId=UUID.randomUUID().toString();
    public PaymentOperationsOutboxPublisher(JdbcTemplate jdbc, KafkaTemplate<String,String> kafka,
            TransactionTemplate transactions, @Value("${app.payment-operations.replay-topic:banking.payment.commands}") String topic) {
        this.jdbc=jdbc; this.kafka=kafka; this.transactions=transactions; this.topic=topic;
    }
    @Scheduled(fixedDelayString="${app.payment-operations.outbox-delay-ms:1000}")
    public void publishPending() {
        List<Map<String,Object>> rows=transactions.execute(status -> jdbc.queryForList(
            "WITH candidates AS (SELECT event_id FROM payment_operations_outbox WHERE published_at IS NULL AND (lease_until IS NULL OR lease_until < NOW()) ORDER BY occurred_at FOR UPDATE SKIP LOCKED LIMIT 50) " +
            "UPDATE payment_operations_outbox o SET lease_owner=?, lease_until=NOW()+INTERVAL '30 seconds' FROM candidates c WHERE o.event_id=c.event_id " +
            "RETURNING o.event_id,o.aggregate_id,o.event_type,o.payload", workerId));
        if(rows==null)return;
        for(Map<String,Object> row:rows){
            UUID eventId=(UUID)row.get("event_id");
            try {
                ProducerRecord<String,String> record=new ProducerRecord<>(topic,String.valueOf(row.get("aggregate_id")),row.get("payload").toString());
                record.headers().add(new RecordHeader("eventId",eventId.toString().getBytes(StandardCharsets.UTF_8)));
                kafka.send(record).get();
                transactions.executeWithoutResult(status -> jdbc.update("UPDATE payment_operations_outbox SET published_at=NOW(),lease_owner=NULL,lease_until=NULL WHERE event_id=? AND lease_owner=? AND published_at IS NULL",eventId,workerId));
            } catch(Exception ex) {
                // Lease expires and another poll retries. A publish/mark crash can duplicate delivery.
            }
        }
    }
}
