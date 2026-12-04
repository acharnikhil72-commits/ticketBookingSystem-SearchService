# Event Search Service

The service indexes and searches event documents in Elasticsearch. It does not
connect to other services or use CDC, Kafka, or Cassandra.

## Requirements

- Java 21
- Docker Compose

Spring Boot resolves `co.elastic.clients:elasticsearch-java` to **9.5.6**.
The Compose file uses Elasticsearch and Kibana 9.5.6 to match.

## Run Elasticsearch and Kibana

```powershell
docker compose up -d
```

Compose uses new container names and the new `event-search-esdata-9-5-6`
volume. It does not use or delete the existing `elastic-esdata` volume.
Elasticsearch and Kibana bind to `127.0.0.1` on ports 9200 and 5601. If your
existing 8.15.3 containers are still using those ports, Compose cannot start
until those ports are free. The existing containers are not stopped or changed.

## Run the application and tests

```powershell
.\mvnw.cmd spring-boot:run
```

The Elasticsearch URL defaults to `http://localhost:9200`. Override it with
`ELASTICSEARCH_URL`:

```powershell
$env:ELASTICSEARCH_URL = "http://localhost:9200"
.\mvnw.cmd spring-boot:run
```

Run tests:

```powershell
.\mvnw.cmd test
```

The `events` index is created on application startup if it does not exist. If
Elasticsearch is unavailable at startup, the application logs the index
initialization failure and Elasticsearch-backed requests return HTTP 503.

## API

Search:

```powershell
curl.exe "http://localhost:8080/v1/search?q=jazz&location=New%20York&date=2026-12-20&page=0&size=10"
```

The `q`, `location`, and `date` filters are optional. `date` must use
`yyyy-MM-dd`; `page` is zero-based and `size` must be from 1 to 50. The response
contains `eventIds`, `page`, `size`, `totalHits`, and `totalPages`.

Index or replace one event (the ID is in the URL):

```powershell
$event = @{
  name = "Jazz in the Park"
  description = "An evening of live jazz"
  venue = "Central Park"
  location = "New York"
  eventDate = "2026-12-20"
  artistId = "artist-42"
} | ConvertTo-Json

Invoke-RestMethod -Method Put -Uri "http://localhost:8080/internal/v1/events/event-100" `
  -ContentType "application/json" -Body $event
```

Bulk index documents:

```powershell
$events = @(
  @{
    id = "event-101"
    name = "Summer Sounds"
    description = "Outdoor music festival"
    venue = "Riverside Stage"
    location = "New York"
    eventDate = "2026-07-12"
    artistId = "artist-43"
  },
  @{
    id = "event-102"
    name = "Indie Night"
    description = "Local bands live"
    venue = "The Foundry"
    location = "Brooklyn"
    eventDate = "2026-07-13"
    artistId = "artist-44"
  }
) | ConvertTo-Json -Depth 5

Invoke-RestMethod -Method Post -Uri "http://localhost:8080/internal/v1/events/bulk" `
  -ContentType "application/json" -Body $events
```

Delete an event:

```powershell
Invoke-RestMethod -Method Delete -Uri "http://localhost:8080/internal/v1/events/event-100"
```

The bulk endpoint accepts an array of event objects. Each includes an `id` and
the same event fields shown for the single-event endpoint.
