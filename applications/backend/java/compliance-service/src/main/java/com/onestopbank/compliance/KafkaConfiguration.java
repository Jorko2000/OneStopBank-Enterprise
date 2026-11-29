package com.onestopbank.compliance;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.util.backoff.FixedBackOff;
@Configuration
@EnableKafka
public class KafkaConfiguration {
 @Bean
 ConcurrentKafkaListenerContainerFactory<String,String> kafkaListenerContainerFactory(
   ConsumerFactory<String,String> consumerFactory,DefaultErrorHandler errorHandler) {
  var factory=new ConcurrentKafkaListenerContainerFactory<String,String>();
  factory.setConsumerFactory(consumerFactory);
  factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.RECORD);
  factory.setCommonErrorHandler(errorHandler);
  return factory;
 }
 @Bean
 DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String,String> template,
   @Value("${app.kafka.dlq-topic:banking.transaction.events.compliance-dlq}") String dlqTopic) {
  var recoverer=new DeadLetterPublishingRecoverer(template,(record,exception)->
    new org.apache.kafka.common.TopicPartition(dlqTopic,record.partition()));
  return new DefaultErrorHandler(recoverer,new FixedBackOff(1000L,3L));
 }
}
