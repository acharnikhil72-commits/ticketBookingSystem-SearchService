package com.SearchService.FiguringOut.config;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;

import com.SearchService.FiguringOut.service.EventSearchService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
class EventCDCListenerTest {

    @Mock
    private EventSearchService eventSearchService;

    private EventCDCListener listener;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = JsonMapper.builder().build();
        listener = new EventCDCListener(eventSearchService, objectMapper);
    }

    @Test
    void consumesDebeziumUpsertAndIndexesEventDocument() {
        ConsumerRecord<String, String> record = record(
                "event-42",
                "{\"payload\":{\"op\":\"u\",\"after\":{\"event_id\":\"event-42\","
                        + "\"name\":\"Jazz Night\",\"event_date\":\"2026-12-20\","
                        + "\"artist_id\":\"artist-7\"}}}");

        listener.consume(record);

        verify(eventSearchService).upsertFromCdc(argThat(event ->
                event.getId().equals("event-42")
                        && event.getName().equals("Jazz Night")
                        && event.getEventDate().toString().equals("2026-12-20")
                        && event.getArtistId().equals("artist-7")));
    }

    @Test
    void consumesDebeziumDeleteAndRemovesEventFromIndex() {
        ConsumerRecord<String, String> record = record(
                "event-42",
                "{\"before\":{\"event_id\":\"event-42\"},\"after\":null,\"op\":\"d\"}");

        listener.consume(record);

        verify(eventSearchService).delete("event-42");
    }

    @Test
    void consumesKafkaTombstoneUsingRecordKey() {
        listener.consume(record("event-42", null));

        verify(eventSearchService).delete("event-42");
    }

    private ConsumerRecord<String, String> record(String key, String value) {
        return new ConsumerRecord<>("mykeyspace.events", 0, 0L, key, value);
    }
}
