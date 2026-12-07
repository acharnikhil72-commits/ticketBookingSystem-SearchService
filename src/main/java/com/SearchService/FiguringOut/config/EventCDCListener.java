package com.SearchService.FiguringOut.config;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import com.SearchService.FiguringOut.model.EventDocument;
import com.SearchService.FiguringOut.service.EventSearchService;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class EventCDCListener {

    private final EventSearchService eventSearchService;
    private final ObjectMapper objectMapper;

    public EventCDCListener(EventSearchService eventSearchService, ObjectMapper objectMapper) {
        this.eventSearchService = eventSearchService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(
            topics = "${app.kafka.events-topic:mykeyspace.events}",
            groupId = "${spring.kafka.consumer.group-id:event-search-group}")
    public void consume(ConsumerRecord<String, String> record) {
        if (record.value() == null) {
            eventSearchService.delete(idFromKey(record.key()));
            return;
        }

        try {
            JsonNode root = objectMapper.readTree(record.value());
            if (root == null || root.isNull()) {
                throw new IllegalArgumentException("CDC message must contain a JSON object");
            }

            JsonNode envelope = unwrapPayload(root);
            String operation = envelope.path("op").asText(null);
            if ("d".equals(operation)) {
                eventSearchService.delete(idFromNode(envelope.path("before"), record.key()));
                return;
            }
            if (operation != null && !operation.equals("c") && !operation.equals("u")
                    && !operation.equals("r")) {
                throw new IllegalArgumentException("Unsupported CDC operation: " + operation);
            }

            JsonNode after = envelope.has("after") ? envelope.get("after") : envelope;
            if (after == null || after.isNull() || !after.isObject()) {
                throw new IllegalArgumentException("CDC message does not contain an event in 'after'");
            }
            EventDocument event = eventFromNode(after);
            if (!StringUtils.hasText(event.getId())) {
                event.setId(idFromKey(record.key()));
            }
            if (!StringUtils.hasText(event.getId())) {
                throw new IllegalArgumentException("CDC event must contain an id");
            }
            eventSearchService.upsertFromCdc(event);
        } catch (JacksonException exception) {
            throw new IllegalArgumentException("CDC message contains invalid JSON", exception);
        }
    }

    private JsonNode unwrapPayload(JsonNode root) {
        JsonNode payload = root.path("payload");
        if (payload.isObject()
                && (payload.has("op") || payload.has("after") || payload.has("before"))) {
            return payload;
        }
        return root;
    }

    private String idFromNode(JsonNode node, String key) {
        String id = readId(node);
        return StringUtils.hasText(id) ? id : idFromKey(key);
    }

    private String readId(JsonNode node) {
        if (node.isObject()) {
            for (String field : new String[] { "id", "eventId", "event_id" }) {
                JsonNode value = node.get(field);
                if (value != null && !value.isNull() && StringUtils.hasText(value.asText())) {
                    return value.asText();
                }
            }
        }
        return null;
    }

    private String idFromKey(String key) {
        if (!StringUtils.hasText(key)) {
            throw new IllegalArgumentException("CDC delete record must contain an event id or Kafka key");
        }
        String trimmedKey = key.trim();
        if (trimmedKey.startsWith("{")) {
            try {
                    JsonNode keyNode = objectMapper.readTree(trimmedKey);
                    String id = readId(keyNode);
                if (StringUtils.hasText(id)) {
                    return id;
                }
                throw new IllegalArgumentException("CDC Kafka key object must contain an event id");
                } catch (JacksonException exception) {
                throw new IllegalArgumentException("CDC Kafka key contains invalid JSON", exception);
            }
        }
        return key;
    }

    private EventDocument eventFromNode(JsonNode node) {
        EventDocument event = new EventDocument();
        event.setId(text(node, "id", "eventId", "event_id"));
        event.setName(text(node, "name", "eventName", "event_name"));
        event.setDescription(text(node, "description"));
        event.setVenue(text(node, "venue"));
        event.setLocation(text(node, "location"));
        event.setArtistId(text(node, "artistId", "artist_id"));

        JsonNode eventDate = first(node, "eventDate", "event_date");
        if (eventDate != null && !eventDate.isNull()) {
                try {
                    event.setEventDate(eventDate.isNumber()
                            ? LocalDate.ofEpochDay(eventDate.asLong())
                            : LocalDate.parse(eventDate.asText()));
                } catch (DateTimeParseException exception) {
                    throw new IllegalArgumentException("CDC event has an invalid event date", exception);
                }
        }
        return event;
    }

    private String text(JsonNode node, String... fields) {
        JsonNode value = first(node, fields);
        return value == null || value.isNull() ? null : value.asText();
    }

    private JsonNode first(JsonNode node, String... fields) {
        for (String field : fields) {
                JsonNode value = node.get(field);
                if (value != null && !value.isNull()) {
                    return value;
                }
        }
        return null;
    }
}