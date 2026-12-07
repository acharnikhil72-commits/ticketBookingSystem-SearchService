package com.SearchService.FiguringOut.kafka;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import com.SearchService.FiguringOut.dto.EventRequest;
import com.SearchService.FiguringOut.service.EventSearchService;

import jakarta.validation.Validator;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Component
public class EventChangeListener {

	private static final Logger LOGGER = LoggerFactory.getLogger(EventChangeListener.class);

	private final EventSearchService service;
	private final JsonMapper mapper;
	private final Validator validator;

	public EventChangeListener(EventSearchService service, JsonMapper mapper, Validator validator) {
		this.service = service;
		this.mapper = mapper;
		this.validator = validator;
	}

	@KafkaListener(topics = "event-changes")
	public void onChange(String message) {
		EventChange change;
		try {
			change = mapper.readValue(message, EventChange.class);
		} catch (JacksonException exception) {
			LOGGER.warn("Skipping unreadable message: {}", message, exception);
			return;
		}

		if (change == null || !StringUtils.hasText(change.id())) {
			LOGGER.warn("Skipping message without an id: {}", message);
		} else if ("delete".equals(change.op())) {
			service.delete(change.id());
			LOGGER.info("Deleted event {}", change.id());
		} else if ("upsert".equals(change.op()) && change.event() != null
				&& validator.validate(change.event()).isEmpty()) {
			service.index(change.id(), change.event());
			LOGGER.info("Indexed event {}", change.id());
		} else {
			LOGGER.warn("Skipping invalid message: {}", message);
		}
	}

	public record EventChange(String op, String id, EventRequest event) {
	}
}
