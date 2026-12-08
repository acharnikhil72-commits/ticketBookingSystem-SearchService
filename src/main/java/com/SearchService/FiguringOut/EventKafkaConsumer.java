
package com.SearchService.FiguringOut;

import java.time.LocalDate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.SearchService.FiguringOut.dto.EventRequest;
import com.SearchService.FiguringOut.service.EventSearchService;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class EventKafkaConsumer {

    private static final Logger log = LoggerFactory.getLogger(EventKafkaConsumer.class);

    private final ObjectMapper objectMapper;
    private final EventSearchService eventSearchService;

    public EventKafkaConsumer(
            ObjectMapper objectMapper,
            EventSearchService eventSearchService) {

        this.objectMapper = objectMapper;
        this.eventSearchService = eventSearchService;
    }

    @KafkaListener(topics = "${app.kafka.topic}", groupId = "${spring.kafka.consumer.group-id}")
    public void consume(String message) {

        try {
            // Convert Kafka message into JSON
            JsonNode root = objectMapper.readTree(message);

            // Get CDC operation
            String operation = root.path("op").asText();

            // DELETE operation
            if ("d".equals(operation)) {

                JsonNode before = root.path("before");

                String id = before.path("id").asText();

                if (id.isBlank()) {
                    throw new IllegalArgumentException(
                            "Event ID missing in delete message");
                }

                eventSearchService.delete(id);

                log.info(
                        "Event deleted from Elasticsearch. ID: {}",
                        id);

                return;
            }

            // CREATE, UPDATE and READ operations
            if ("c".equals(operation)
                    || "u".equals(operation)
                    || "r".equals(operation)
                    || "i".equals(operation)) {

                JsonNode after = root.path("after");

                String id = after.path("id").asText();

                if (id.isBlank()) {
                    throw new IllegalArgumentException(
                            "Event ID missing in message");
                }

                String eventDate = after.path("eventDate").asText();

                if (eventDate.isBlank()) {
                    throw new IllegalArgumentException(
                            "Event date missing in message");
                }

                EventRequest eventRequest = new EventRequest(
                        after.path("name").asText(),
                        after.path("description").asText(null),
                        after.path("venue").asText(),
                        after.path("location").asText(),
                        LocalDate.parse(eventDate),
                        after.path("artistId").asText());

                eventSearchService.index(id, eventRequest);

                log.info(
                        "Event indexed/updated in Elasticsearch. ID: {}",
                        id);

                return;
            }

            log.warn("Unknown CDC operation: {}", operation);

        } catch (Exception exception) {

            log.error(
                    "Failed to process Kafka message: {}",
                    message,
                    exception);

            throw new RuntimeException(
                    "Failed to process event CDC message",
                    exception);
        }
    }
}
