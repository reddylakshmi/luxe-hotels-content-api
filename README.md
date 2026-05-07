# Luxe Hotels — Content REST API

Reference Spring Boot backend for the **content** domain of the
[`luxe-hotels-graphqlwithJava`](https://github.com/reddylakshmi/luxe-hotels-graphqlwithJava)
federated GraphQL platform. Demonstrates how a real downstream service plugs
into a federated subgraph: the `subgraph-content` module ships two
`ContentDataSource` implementations (mock + REST) selected at startup by
whether `luxe.backend.base-url` is set.

This service serves the REST one. With it running, the content subgraph stops
returning in-memory mock data and starts forwarding fetches here over HTTP.

## Stack

- Spring Boot 3.3.4, Java 21, virtual threads
- Plain Spring Web (no Spring Data) — articles/inspirations/spotlights/etc.
  are loaded from JSON resource files at startup into in-memory maps
- JaCoCo 0.8.12 for coverage

## Endpoints

Base path: `/api/content`

| Method | Path                              | Returns                          |
|--------|-----------------------------------|----------------------------------|
| GET    | `/articles`                       | List articles with optional `category`, `tag`, `hotelId` filters |
| GET    | `/articles/featured`              | Top N latest published articles  |
| GET    | `/articles/{id}`                  | One article by id                |
| GET    | `/articles/by-slug/{slug}`        | One article by slug              |
| POST   | `/articles/by-ids`                | Articles in request order        |
| GET    | `/inspirations`                   | List with `destination`, `season`, `limit` |
| POST   | `/inspirations/by-ids`            | Inspirations in request order    |
| GET    | `/brand-story`                    | Single brand story object        |
| GET    | `/deal-spotlights`                | List with optional `active` flag |
| POST   | `/spotlights/by-ids`              | Spotlights in request order      |
| GET    | `/collections/by-slug/{slug}`     | One content collection by slug   |

Health: `/actuator/health` (port `7006` by default).

## Run it

```bash
mvn -q package -DskipTests
java -jar target/luxe-hotels-content-api-1.0.0-SNAPSHOT.jar
# → http://localhost:7006/api/content/articles
```

To wire the GraphQL subgraph at this backend (assuming the federated stack is
also running locally):

```bash
cd ../luxe-hotels-graphqlwithJava
LUXE_CONTENT_BACKEND_URL=http://localhost:7006 \
  java -jar subgraph-content/target/subgraph-content-1.0.0-SNAPSHOT.jar \
       --spring.profiles.active=dev --server.port=4006
```

The subgraph's `ContentRestDataSource` reads `luxe.backend.base-url` and starts
calling this service.

## Layout

```
src/main/
├── java/com/luxe/contentapi/
│   ├── ContentApiApplication.java
│   ├── controller/ContentController.java       ← depends on ContentRepository
│   ├── dto/Dtos.java                            ← wire-format records
│   └── repository/
│       ├── ContentRepository.java               ← swap point (interface)
│       └── JsonResourceContentRepository.java   ← default impl, loads JSON
└── resources/
    ├── application.yml
    └── seed/
        ├── articles.json        (16 articles, EN/FR/ES localised)
        ├── inspirations.json    (11 destinations across 4 seasons)
        ├── spotlights.json      (8 deal spotlights, mixed status)
        ├── collections.json     (5 themed collections)
        └── brand-story.json     (1 brand story, 3 pillars)
```

## Migrating to a real database

The `ContentRepository` interface is the swap point. To switch to JDBC / JPA /
Mongo / etc.:

1. Implement `ContentRepository` in a new `JdbcContentRepository` (or similar).
2. Mark the new bean `@Primary` or remove `JsonResourceContentRepository`.
3. Use the `seed/*.json` files as the initial dataset for the migration.

Nothing in the controller layer or the wire DTOs needs to change.

## Tests

```bash
mvn verify
```

Two test classes:
- `JsonResourceContentRepositoryTest` — pure unit tests on the loader (no Spring)
- `ContentApiIntegrationTest` — full Spring Boot, exercises every REST endpoint over HTTP
- 30 tests total, ~99% instruction coverage / ~85% branch coverage on JaCoCo
