package com.SearchService.FiguringOut.model;

import java.time.LocalDate;

import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

@Document(indexName = "events", createIndex = false)
public class EventDocument {

	@Field(type = FieldType.Keyword)
	private String id;

	@Field(type = FieldType.Text)
	private String name;

	@Field(type = FieldType.Text)
	private String description;

	@Field(type = FieldType.Text)
	private String venue;

	@Field(type = FieldType.Keyword)
	private String location;

	@Field(type = FieldType.Date)
	private LocalDate eventDate;

	@Field(type = FieldType.Keyword)
	private String artistId;

	public EventDocument() {
	}

	public EventDocument(String id, String name, String description, String venue, String location, LocalDate eventDate,
			String artistId) {
		this.id = id;
		this.name = name;
		this.description = description;
		this.venue = venue;
		this.location = location;
		this.eventDate = eventDate;
		this.artistId = artistId;
	}

	public String getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public String getDescription() {
		return description;
	}

	public String getVenue() {
		return venue;
	}

	public String getLocation() {
		return location;
	}

	public LocalDate getEventDate() {
		return eventDate;
	}

	public String getArtistId() {
		return artistId;
	}
}
