README
 · MD


# Event Search Service
 
A search service for an event booking system, built with Spring Boot and Elasticsearch. It supports full-text search with typo tolerance, filtering by location and date, and pagination.
 
## Architecture
 
```mermaid
flowchart LR
    C[Client / Postman] --> S[Search Service :8081]
    S --> E[(Elasticsearch :9200)]
    K[Kibana :5601] --> E
```
 
The search API returns event IDs. Full event and seat details belong to the Event Service. The two services are not connected yet, so data is added through the internal indexing API.
 
## Tech Stack
 
| Component | Version |
|---|---|
| Java | 21 or later |
| Spring Boot | 4.2.0 |
| Spring Data Elasticsearch | managed by Spring Boot |
| Elasticsearch and Kibana | 9.5.6 |
| Build tool | Maven |
 
## Prerequisites
 
- JDK 21 or later
- Docker Desktop
- Git
- Postman or curl
 
## Getting Started
 
### 1. Clone the repository
 
```bash
git clone <your-repository-url>
cd <project-folder>
```
 
### 2. Start Elasticsearch and Kibana
 
Save this as `docker-compose.yml`:
 
```yaml
services:
  elasticsearch:
    image: docker.elastic.co/elasticsearch/elasticsearch:9.5.6
    container_name: elasticsearch9
    environment:
      - discovery.type=single-node
      - xpack.security.enabled=false
      - ES_JAVA_OPTS=-Xms1g -Xmx1g
    ports:
      - "127.0.0.1:9200:9200"
    volumes:
      - esdata9:/usr/share/elasticsearch/data
 
  kibana:
    image: docker.elastic.co/kibana/kibana:9.5.6
    container_name: kibana9
    environment:
      - ELASTICSEARCH_HOSTS=http://elasticsearch:9200
    ports:
      - "127.0.0.1:5601:5601"
    depends_on:
      - elasticsearch
 
volumes:
  esdata9:
```
 
```bash
docker compose up -d
curl http://localhost:9200
```
 
Security is disabled for local learning only. Do not use this setup in production.
 
### 3. Run the service
 
Windows:
 
```bat
mvnw.cmd spring-boot:run
```
 
Linux or macOS:
 
```bash
./mvnw spring-boot:run
```
 
The service starts on `http://localhost:8081` and creates the `events` index if it does not exist.
 

 
### Search parameters
 
| Parameter | Required | Default | Description |
|---|---|---|---|
| `q` | No | - | Searches name, description and venue |
| `location` | No | - | Filter by city |
| `date` | No | - | Filter by date (`yyyy-MM-dd`) |
| `page` | No | 0 | Page number, 0 or more |
| `size` | No | 10 | Page size, 1 to 50 |
 
### Add one event
 
`PUT /internal/v1/events/1`
 
```json
{
  "name": "Arijit Singh Live",
  "description": "Music concert",
  "venue": "Palace Grounds",
  "location": "Bengaluru",
  "eventDate": "2026-12-20",
  "artistId": "a1"
}
```
 
### Add many events
 
`POST /internal/v1/events/bulk`
 
```json
[
  {
    "id": "2",
    "name": "Standup Comedy Night",
    "description": "Live comedy show",
    "venue": "Phoenix Arena",
    "location": "Bengaluru",
    "eventDate": "2026-12-25",
    "artistId": "a2"
  },
  {
    "id": "3",
    "name": "Sunburn Festival",
    "description": "Electronic music festival",
    "venue": "Phoenix Arena",
    "location": "Mumbai",
    "eventDate": "2026-12-28",
    "artistId": "a3"
  }
]
```
 
### Search
 
```bash
curl "http://localhost:8080/v1/search?q=comedy&location=bengaluru&date=2026-12-25&page=0&size=10"
```
 
```json
{
  "eventIds": ["2"],
  "page": 0,
  "size": 10,
  "totalHits": 1,
  "totalPages": 1
}
```
 
### Delete
 
```bash
curl -X DELETE http://localhost:8080/internal/v1/events/3
```
 
## Inspect Data in Elasticsearch
 
```bash
curl "http://localhost:9200/_cat/indices?v"
curl "http://localhost:9200/events/_search?pretty"
curl "http://localhost:9200/events/_doc/2?pretty"
curl "http://localhost:9200/events/_mapping?pretty"
```
 
## Elasticsearch Concepts
 
| Elasticsearch | Rough database equivalent |
|---|---|
| Index | Table |
| Document | Row |
| Field | Column |
| Mapping | Schema |
 
- **Node:** a single running Elasticsearch server.
- **Cluster:** a group of one or more nodes working together.
- **Shard:** a piece of an index. Replicas are copies of shards.
- **`_source`:** the original JSON you send.
- **Metadata:** fields such as `_index` and `_id` that identify a document.
 
## The Elastic Stack
 
- **Elasticsearch:** stores, searches and analyses data.
- **Kibana:** web interface for queries and dashboards.
- **Logstash:** data pipeline that collects, transforms and sends data to Elasticsearch, Kafka and other destinations.
- **Beats:** lightweight data shippers that collect logs and metrics.
- **X-Pack features:** security, monitoring, machine learning, graph (relationship analysis) and the SQL API, which can also translate SQL into Query DSL. Some features need a paid license.
 
This project uses only Elasticsearch and Kibana.
 
## Troubleshooting
 
| Problem | Fix |
|---|---|
| `status: 400` at startup from `indices.exists` | Check that the server and Java client are both version 9 |
| `503` from the API | Run `docker ps` and confirm `elasticsearch9` is up |
| `400` on bulk insert | Use `POST` and send a JSON array |
| `venue=` has no effect | There is no venue parameter; use `q=` |
 
## Stop the Stack
 
```bash
docker compose stop
```
 
`docker compose down -v` also deletes the stored data.
 
## Roadmap
 
- Connect the Event Service (Cassandra) to the Search Service
- Add a data sync pipeline
- Add a venue filter
- Enable security for non-local environments
