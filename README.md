# URL Shortener + Analytics

A production-ready URL shortener built with **Java 17 + Spring Boot 3.3.5**.
Turn long links into short codes, redirect visitors, and read click analytics —
total clicks, clicks per day, top referrers, device breakdown and country
breakdown — plus a QR code for every link.

> Day 3 of a 30-day professional portfolio: one production-ready repo a day.
> Stack: Java + Spring Boot + React · See the
> [30-day plan](https://github.com/tigerhunyawr-droid) for the full list.

## Features

- **Short links** — random base62 codes (`/aB3x9Q`), or your own **custom alias** (`/my-project`)
- **Click analytics** — total clicks, clicks per day (last 30 days), top referrers,
  device breakdown (desktop / mobile / tablet / bot) and country breakdown
- **QR codes** — a PNG QR code for every short link (`GET /api/v1/urls/{code}/qr`)
- **Expiry dates** — links stop working after their `expiresAt` (HTTP 410 Gone)
- **Deactivation** — delete a link without losing its analytics (soft delete)
- **Reserved codes** — `api`, `actuator`, `swagger-ui`, `h2-console` etc. can never
  be handed out as codes, so app routes never collide with short links
- **RFC 7807 errors** — one consistent `application/problem+json` error shape
- **Swagger UI** — interactive docs at `/swagger-ui.html`
- **PostgreSQL in prod, H2 in dev** — zero setup to run locally
- **Docker + GitHub Actions CI** — build, test and run anywhere

## Quick start

```bash
# Java 17 required
./mvnw test          # or: mvn test
./mvnw spring-boot:run
```

The API is then at `http://localhost:8080`. Swagger UI: `http://localhost:8080/swagger-ui.html`.

### Docker

```bash
docker compose up --build
# app on http://localhost:8080, PostgreSQL on localhost:5432
```

## API

Base path: `/api/v1/urls`. The short link itself is `GET /{code}`.

### Create a short link

```bash
curl -X POST http://localhost:8080/api/v1/urls \
  -H 'Content-Type: application/json' \
  -d '{"originalUrl": "https://example.com/some/very/long/page"}'
```

```json
{
  "code": "aB3x9Q",
  "shortUrl": "http://localhost:8080/aB3x9Q",
  "originalUrl": "https://example.com/some/very/long/page",
  "createdAt": "2026-12-23T10:00:00Z",
  "expiresAt": null,
  "clickCount": 0,
  "active": true
}
```

Custom alias and expiry:

```bash
curl -X POST http://localhost:8080/api/v1/urls \
  -H 'Content-Type: application/json' \
  -d '{"originalUrl": "https://example.com", "customAlias": "my-project",
       "expiresAt": "2027-01-23T00:00:00Z"}'
```

### Redirect

```bash
curl -i http://localhost:8080/aB3x9Q
# HTTP/1.1 302 Found
# Location: https://example.com/some/very/long/page
```

Every visit records a click event (referrer, device, country, IP).

### Analytics

```bash
curl http://localhost:8080/api/v1/urls/aB3x9Q/stats
```

```json
{
  "code": "aB3x9Q",
  "totalClicks": 42,
  "clicksByDay": {"2026-12-22": 30, "2026-12-23": 12},
  "topReferrers": {"https://google.com": 25, "direct": 17},
  "deviceBreakdown": {"MOBILE": 28, "DESKTOP": 14},
  "countryBreakdown": {"PK": 40, "Unknown": 2}
}
```

### QR code

```bash
curl http://localhost:8080/api/v1/urls/aB3x9Q/qr -o qr.png
# 256x256 PNG of the short URL — point a phone camera at it
```

### List & delete

```bash
curl "http://localhost:8080/api/v1/urls?page=0&size=20"   # newest first
curl -X DELETE http://localhost:8080/api/v1/urls/aB3x9Q   # 204, analytics kept
```

### Error responses (RFC 7807)

```json
{
  "type": "https://github.com/tigerhunyawr-droid/url-shortener#error-responses",
  "title": "Short link not found",
  "status": 404,
  "detail": "No short link found for code 'nope12'.",
  "instance": "/api/v1/urls/nope12"
}
```

| Status | Meaning |
| ------ | ------- |
| 400 | Validation failed (bad URL, bad alias, past expiry) |
| 404 | Unknown or deactivated code |
| 409 | Custom alias already taken (or reserved) |
| 410 | Link expired |
| 500 | Unexpected error (never leaks internals) |

## Country lookup — how it works

Country data needs an outside source, so this project is honest about it:

- **Default: off.** `shortener.geoip.enabled=false`, and every click records
  country `"Unknown"`. Private/loopback IPs record `"Local"`.
- **Enable it** with `shortener.geoip.enabled=true` and the app uses the **free
  ip-api.com** endpoint (no API key, 45 requests/minute on the free tier),
  with an 800 ms timeout and a per-IP cache. A slow or failed lookup never
  slows down a redirect — it degrades to `"Unknown"`.
- For offline, high-volume resolution, swap `GeoLocationService` for a
  MaxMind GeoLite2 database lookup (see the class javadoc).

## Configuration

| Property | Default | Description |
| -------- | ------- | ----------- |
| `shortener.base-url` | `http://localhost:8080` | Public base URL shown in `shortUrl` (`SHORTENER_BASE_URL` in prod) |
| `shortener.code-length` | `6` | Length of random codes (62^6 ≈ 56.7B combinations) |
| `shortener.max-code-attempts` | `10` | Collision retries before giving up |
| `shortener.qr-size` | `256` | QR image size in pixels |
| `shortener.geoip.enabled` | `false` | Enable free ip-api.com country lookup |
| `shortener.geoip.timeout-ms` | `800` | Lookup timeout |

Production (`SPRING_PROFILES_ACTIVE=prod`): PostgreSQL via `DATABASE_URL`,
`DATABASE_USER`, `DATABASE_PASSWORD`; set `SHORTENER_BASE_URL` to your domain.

## Project structure

```
src/main/java/com/taimoor/urlshortener/
├── UrlShortenerApplication.java   # entry point
├── config/                        # OpenAPI docs, @ConfigurationProperties
├── controller/                    # ShortUrlController (API), RedirectController (GET /{code})
├── dto/                           # request/response shapes
├── exception/                     # domain exceptions + RFC 7807 handler
├── model/                         # ShortUrl, ClickEvent, DeviceType (JPA)
├── repository/                    # Spring Data JPA (JPQL group-by analytics)
└── service/                       # ShortUrlService, AnalyticsService,
                                   # CodeGenerator, DeviceDetector,
                                   # GeoLocationService, QrCodeService
```

## Design notes

- **Click counting is transactional**: the counter and the event row are saved
  in the same transaction, so the total never drifts from the event log.
- **Per-day stats are bucketed in Java** (UTC calendar day) because JPQL has
  no portable date-truncation; the grouped breakdowns are JPQL `GROUP BY`
  queries, which run identically on H2 and PostgreSQL.
- **Device detection is dependency-free** — a small User-Agent classifier
  (bots first, then tablets, phones, desktops).
- **QR codes use ZXing** with error-correction level M, so a slightly smudged
  printout still scans.

## Tests

```bash
./mvnw test
```

Unit tests for code generation, device detection, QR codes, GeoIP and the
service layer; MockMvc tests for the API (validation, 409/404, stats, QR);
and a full `@SpringBootTest` redirect suite against H2 (302 + click recorded,
expiry → 410, deactivation → 404, app routes never treated as codes).

## License

MIT — see [LICENSE](LICENSE).
