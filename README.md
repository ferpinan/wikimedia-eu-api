# Wikimedia EU API

A Spring Boot API for querying and broadcasting Wikimedia edit statistics stored in **Redis**. It is designed to work
with a consumer that populates Redis with statistics for the Basque Wikipedia event stream.

## Core Functionality

1. **REST API:** Retrieves daily and monthly edit counts and rankings.
2. **Real-time Updates:** Broadcasts statistics to subscribers using **STOMP over WebSocket**.
3. **Leaderboards:** Returns up to 10 users and articles ordered by their Redis scores.
4. **Recent Activity:** Returns up to 10 recently active articles for a given day.

The API reads existing statistics from Redis; it does not consume Kafka events or write them to MongoDB.

## Technology Stack

* **Java 17** (the Docker image uses Java 21)
* **Spring Boot 4.x**
* **Spring Data Redis**
* **Spring Web** and **Spring WebSocket**
* **Maven**

## Configuration

Configure the Redis connection using environment variables:

| YAML Property                | Environment Variable         | Description           |
|:-----------------------------|:-----------------------------|:----------------------|
| `spring.data.redis.host`     | `SPRING_DATA_REDIS_HOST`     | Redis server hostname |
| `spring.data.redis.port`     | `SPRING_DATA_REDIS_PORT`     | Redis server port     |
| `spring.data.redis.password` | `SPRING_DATA_REDIS_PASSWORD` | Redis password        |

`application.yml` leaves these values empty. Supply values appropriate for your Redis instance and keep credentials
out of source control. The API listens on port `8080` by default; `SERVER_PORT` can be used to change it.

## Execution Instructions

### Prerequisites

* A **Redis** server accessible by the application, populated with the key patterns described below.
* **Java 17 or later** and **Maven** for local builds.
* **Docker Compose** for containerized deployment.

### Option A: Local Execution (Development)

1. Configure the Redis connection:
   ```bash
   export SPRING_DATA_REDIS_HOST=localhost
   export SPRING_DATA_REDIS_PORT=6379
   export SPRING_DATA_REDIS_PASSWORD='<redis-password>'
   ```
   Set the password to match your Redis configuration.
2. Build the project:
   ```bash
   mvn clean package -DskipTests
   ```
3. Run the application:
   ```bash
   java -jar target/wikimedia-eu-api-0.1.0-SNAPSHOT.jar
   ```

The API is available at `http://localhost:8080`.

### Option B: Docker Deployment

The following Docker Compose configuration connects the API to a Redis server on an existing Docker network:

1. Create a `docker-compose.yml` file:
   ```yaml
   services:
     wikimedia-eu-api:
       image: ferpinan/wikimedia-eu-api:latest
       container_name: wikimedia-eu-api
       ports:
         - "8090:8080"
       environment:
         SPRING_DATA_REDIS_HOST: redis
         SPRING_DATA_REDIS_PORT: 6379
         SPRING_DATA_REDIS_PASSWORD: pass
       networks:
         - ferpinan-network
       restart: unless-stopped

   networks:
     ferpinan-network:
       external: true
   ```
2. Ensure `ferpinan-network` already exists and Redis is reachable on that network as `redis`. Replace `pass` with
   the actual Redis password; use a secret-management mechanism appropriate for your deployment.
3. Start the service:
   ```bash
   docker compose up -d
   ```

The API is available at `http://localhost:8090`. This Compose file does not create Redis or the external network.

## API Endpoints

| Method | Endpoint | Parameter | Default |
|:-------|:---------|:----------|:--------|
| `GET` | `/api/stats/daily` | `date` in `YYYY-MM-DD` format | Current date |
| `GET` | `/api/stats/monthly` | `month` in `YYYY-MM` format | Current month |

Defaults use the application server's local date. The supplied date or month is used directly to construct Redis keys.

```bash
curl 'http://localhost:8080/api/stats/daily?date=2026-01-15'
curl 'http://localhost:8080/api/stats/monthly?month=2026-01'
```

Example daily response:

```json
{
  "editCount": 42,
  "userRanking": [{"name": "ExampleUser", "score": 12.0}],
  "articleRanking": [{"name": "Example article", "score": 8.0}],
  "recentArticles": [{"name": "Example article", "score": 1768485600.0}]
}
```

Ranking entries contain the Redis member name and score. A missing edit counter returns `0`; missing rankings return
empty lists. For monthly responses, `recentArticles` is `null`.

## WebSocket Updates

Connect a STOMP client to `/stats-ws` and subscribe to:

| Destination | Update interval | Payload |
|:------------|:----------------|:--------|
| `/topic/daily-stats` | 5 seconds | Daily `StatsDto` for the current date |
| `/topic/monthly-stats` | 60 seconds | Monthly `StatsDto` for the current month |
| `/topic/yearly-stats` | 60 seconds | Yearly `StatsDto` for the current year |
| `/topic/alltime-stats` | 60 seconds | All-time `StatsDto` |

Each subscription, including one made after reconnecting, immediately receives the current statistics read from
Redis. The initial message goes only to that subscription; subsequent updates are broadcast at the intervals above,
which are fixed delays after each scheduled invocation. Dates use the application server's local date.

## Redis Key Patterns

The API reads these keys, which must be populated by an external producer:

| Key | Redis type | Purpose |
|:----|:-----------|:--------|
| `edit-stats:daily:{date}` | String | Daily edit count |
| `edit-stats:monthly:{month}` | String | Monthly edit count |
| `edit-stats:yearly:{year}` | String | Yearly edit count |
| `edit-stats:alltime` | String | All-time edit count |
| `user-ranking:daily:{date}` | Sorted set | Daily user ranking |
| `user-ranking:monthly:{month}` | Sorted set | Monthly user ranking |
| `user-ranking:yearly:{year}` | Sorted set | Yearly user ranking |
| `user-ranking:alltime` | Sorted set | All-time user ranking |
| `article-ranking:daily:{date}` | Sorted set | Daily article ranking |
| `article-ranking:monthly:{month}` | Sorted set | Monthly article ranking |
| `article-ranking:yearly:{year}` | Sorted set | Yearly article ranking |
| `article-ranking:alltime` | Sorted set | All-time article ranking |
| `articles:daily:{date}` | Sorted set | Recent articles, ordered by score (timestamp) |

Rankings are returned in descending score order and limited to 10 entries.
