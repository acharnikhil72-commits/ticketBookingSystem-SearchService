package com.SearchService.FiguringOut.config;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.SearchService.FiguringOut.service.EventSearchService;

@Component
public class EventCDCListener {

    private final EventSearchService eventSearchService;

    public EventCDCListener(EventSearchService eventSearchService) {
        this.eventSearchService = eventSearchService;
    }

    @KafkaListener(topics = "mykeyspace.events", groupId = "event-search-group")
    public void consume(String message) {

        System.out.println("Received Cassandra CDC event: " + message);

        // Next: deserialize Debezium event
        // Extract event data
        // Update Elasticsearch
    }
}