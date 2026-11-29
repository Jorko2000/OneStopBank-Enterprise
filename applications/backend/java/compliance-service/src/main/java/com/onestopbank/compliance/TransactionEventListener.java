package com.onestopbank.compliance;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
@Component
public class TransactionEventListener {
 private static final Logger log=LoggerFactory.getLogger(TransactionEventListener.class);
 private final ObjectMapper mapper; private final ComplianceApplicationService service;
 public TransactionEventListener(ObjectMapper mapper,ComplianceApplicationService service){this.mapper=mapper;this.service=service;}
 @KafkaListener(topics="${app.kafka.transaction-topic:banking.transaction.events}",
   groupId="${app.kafka.group-id:onestopbank-compliance}")
 public void onMessage(String payload) throws Exception {
  var event=mapper.readValue(payload,ComplianceModels.PostedTransactionEvent.class);
  service.consumePostedEvent(event);
  log.info("Processed compliance transaction event {}",event.eventId());
 }
}
