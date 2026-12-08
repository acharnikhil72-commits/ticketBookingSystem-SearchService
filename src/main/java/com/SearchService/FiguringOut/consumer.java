package com.SearchService.FiguringOut;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

@Component
public class consumer {
    private static final Logger log = LoggerFactory.getLogger(consumer.class);

    @KafkaListener(topics = "${app.kafka.topic}")
    public void consume(
            String message,
            @Header(KafkaHeaders.RECEIVED_KEY) String key) {

        log.info("Received CDC message from Kafka");

        log.info("Message Key: {}", key);

        log.info("Message Body: {}", message);
    }
}
