<div align="center">

# 🎬 CINEBOOK API - CINEMA TICKET BOOKING SYSTEM
### *Hệ Thống Đặt Vé Xem Phim Phân Tán, Tìm Kiếm Toàn Văn & Đồng Bộ Sự Kiện Thời Gian Thực*

[![Java 21](https://img.shields.io/badge/Java-21-orange.svg?style=flat-square&logo=openjdk)](https://www.oracle.com/java/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.0-brightgreen.svg?style=flat-square&logo=springboot)](https://spring.io/projects/spring-boot)
[![MySQL](https://img.shields.io/badge/MySQL-8.0-blue.svg?style=flat-square&logo=mysql)](https://www.mysql.com/)
[![Redis](https://img.shields.io/badge/Redis-7.2-red.svg?style=flat-square&logo=redis)](https://redis.io/)
[![Elasticsearch](https://img.shields.io/badge/Elasticsearch-9.4-005571.svg?style=flat-square&logo=elasticsearch)](https://www.elastic.co/)
[![Apache Kafka](https://img.shields.io/badge/Apache%20Kafka-3.9%20KRaft-231F20.svg?style=flat-square&logo=apachekafka)](https://kafka.apache.org/)
[![Debezium](https://img.shields.io/badge/Debezium-2.7%20CDC-green.svg?style=flat-square)](https://debezium.io/)
[![Docker](https://img.shields.io/badge/Docker-Enabled-2496ED.svg?style=flat-square&logo=docker)](https://www.docker.com/)
[![GitHub Actions](https://img.shields.io/badge/CI%2FCD-GitHub%20Actions-2088FF.svg?style=flat-square&logo=githubactions)](https://github.com/features/actions)
[![License](https://img.shields.io/badge/License-MIT-yellow.svg?style=flat-square)](LICENSE)

[![Live Demo](https://img.shields.io/badge/Live%20Demo-Website-brightgreen?style=for-the-badge)](http://ec2-16-179-11-232.ap-southeast-2.compute.amazonaws.com/)
[![Swagger UI](https://img.shields.io/badge/API%20Docs-Swagger%20UI-85EA2D?style=for-the-badge&logo=swagger&logoColor=black)](http://ec2-16-179-11-232.ap-southeast-2.compute.amazonaws.com:8080/swagger-ui/index.html)

<p align="center">
  <b>CineBook</b> là hệ thống Backend xây dựng bằng Java 21 &amp; Spring Boot 4.1.0, giải quyết các bài toán hệ thống phân tán thực tế: khóa ghế đồng thời bằng Redis, cập nhật ghế thời gian thực qua WebSocket/STOMP, tìm kiếm phim toàn văn tiếng Việt trên Elasticsearch, đồng bộ dữ liệu MySQL → Elasticsearch theo kiến trúc Transactional Outbox + Debezium CDC + cụm Kafka 3 Broker (KRaft) với Non-Blocking Retry, thanh toán VNPay HMAC-SHA512 và CI/CD tự động rollback lên AWS EC2.
</p>

</div>

---

## 📌 MỤC LỤC
1. [Điểm Nổi Bật Về Kỹ Thuật](#-điểm-nổi-bật-về-kỹ-thuật)
2. [Kiến Trúc Hệ Thống & Luồng Đồng Bộ](#-kiến-trúc-hệ-thống--luồng-đồng-bộ)
3. [Công Nghệ & Công Cụ Sử Dụng](#-công-nghệ--công-cụ-sử-dụng)
4. [Mô Hình Dữ Liệu](#-mô-hình-dữ-liệu)
5. [Tập Lệnh RESTful API](#-tập-lệnh-restful-api)
6. [Chiến Lược Kiểm Thử](#-chiến-lược-kiểm-thử)
7. [Hạ Tầng Docker & CI/CD Auto-Rollback](#-hạ-tầng-docker--cicd-auto-rollback)
8. [Hướng Dẫn Cài Đặt & Khởi Chạy](#-hướng-dẫn-cài-đặt--khởi-chạy)
9. [Bảo Mật & Best Practices](#-bảo-mật--best-practices)

---

## 🚀 ĐIỂM NỔI BẬT VỀ KỸ THUẬT

### 1. Tìm Kiếm Phim Tiếng Việt & Xếp Hạng Độ Liên Quan (Elasticsearch 9.4)
- Cấu hình analyzer riêng [`movie-settings.json`](src/main/resources/elasticsearch/movie-settings.json) (`vietnamese_analyzer`: `standard` + `lowercase` + `asciifolding`), hỗ trợ tìm kiếm có dấu/không dấu tiếng Việt.
- Tài liệu [`MovieDocument`](src/main/java/com/example/booking_film/document/MovieDocument.java) chỉ đánh index các trường phục vụ tìm kiếm & lọc (`title`, `description`, `director`, `cast`, `genreNames`, `status`), đặt `index = false` cho các trường còn lại để tiết kiệm tài nguyên.
- Truy vấn động [`MovieSearchRepositoryCustomImpl`](src/main/java/com/example/booking_film/repository/impl/MovieSearchRepositoryCustomImpl.java) dùng `BoolQuery` + `multiMatch` với `fuzziness("AUTO")` (chịu lỗi gõ sai), trọng số ưu tiên (`title^3`, `director^2`, `cast^2`, `genreNames^2`, `description`), lọc `status` bằng `filter` (tận dụng filter cache) và ưu tiên `_score` giảm dần trước khi dùng trường sắp xếp phụ (`title.keyword`, `releaseDate`, `rating`, `duration`, `createdAt`).

### 2. Đồng Bộ Event-Driven: Transactional Outbox + Debezium CDC + Kafka 3 Broker + Non-Blocking Retry
- **Chống lỗi Dual-Write & Sự kiện ma:** Thay vì ghi song song DB và Kafka, mọi thao tác thêm/sửa/xóa phim trong [`MovieServiceImpl`](src/main/java/com/example/booking_film/service/impl/MovieServiceImpl.java) và cập nhật tên thể loại trong [`GenreServiceImpl`](src/main/java/com/example/booking_film/service/impl/GenreServiceImpl.java) ghi trực tiếp bản ghi vào bảng `outbox_events` ([`OutboxEvent`](src/main/java/com/example/booking_film/entity/OutboxEvent.java)) **trong cùng `@Transactional` với MySQL**.
- **Debezium CDC & Outbox Event Router:** Debezium MySQL Connector ([`register-mysql-outbox-connector.json`](debezium/register-mysql-outbox-connector.json)) đọc MySQL Binlog (`ROW` / `FULL`), bỏ qua `UPDATE` và `DELETE` (`skipped.operations: u,d`), dùng SMT `io.debezium.transforms.outbox.EventRouter` định tuyến trực tiếp sự kiện sang topic `movie-sync-events` với key là `movieId`.
- **Cụm Kafka 3 Broker (KRaft) & Non-Blocking Retry:**
  - Topic `movie-sync-events` cấu hình **3 partitions, 3 replicas, `min.insync.replicas = 2`** ([`KafkaTopicConfig`](src/main/java/com/example/booking_film/config/KafkaTopicConfig.java)), chịu lỗi khi 1 broker ngừng hoạt động.
  - Consumer [`MovieSyncConsumer`](src/main/java/com/example/booking_film/consumer/MovieSyncConsumer.java) dùng `@RetryableTopic` (4 lần thử với `@BackOff` `5s → 10s → 20s`, `concurrency = 3`, `ack-mode = batch`, `ErrorHandlingDeserializer`), phân loại lỗi không thể retry (`DeserializationException`, `IllegalArgumentException`, `NullPointerException`, `NonTransientDataAccessException`, `MappingException`, [`NonRetryableSyncException`](src/main/java/com/example/booking_film/customexception/NonRetryableSyncException.java) cho lỗi Elasticsearch `4xx` trừ `429`) tách riêng khỏi lỗi hạ tầng tạm thời (`5xx`, timeout, rớt mạng).
- **Initial Sync, Reindex & Dọn dẹp Outbox:** Tự động nạp dữ liệu phim từ MySQL nếu index Elasticsearch trống lúc khởi động ([`BookingFilmApplication`](src/main/java/com/example/booking_film/BookingFilmApplication.java)), cung cấp API `POST /api/movies/reindex` cho Admin và job [`OutboxCleanupScheduler`](src/main/java/com/example/booking_film/scheduler/OutboxCleanupScheduler.java) dọn các bản ghi `outbox_events` cũ lúc 03:00 sáng mỗi ngày.

### 3. Xử Lý Tranh Chấp Ghế Đồng Thời (Redis Distributed Lock)
- Áp dụng **Redis `SETNX` (atomic lock)** giữ chỗ ghế trong 15 phút (`900s`), kèm **Automatic Rollback** giải phóng toàn bộ ghế đã giữ nếu có bất kỳ ghế nào trong danh sách bị tranh chấp.
- Tự động nhả ghế khi đơn hàng hết hạn chờ thanh toán thông qua Redis Key Expiration Listener ([`RedisKeyExpiredListener`](src/main/java/com/example/booking_film/event/RedisKeyExpiredListener.java)).

### 4. Đồng Bộ Trạng Thái Ghế Thời Gian Thực (WebSocket / STOMP)
- Cấu hình tại [`WebSocketConfig`](src/main/java/com/example/booking_film/config/WebSocketConfig.java) (`/ws` hỗ trợ SockJS).
- Broadcast thay đổi trạng thái ghế qua topic `/topic/showtimes/{showtimeId}/seats` để tất cả người dùng đang mở sơ đồ ghế thấy biến động tức thì.

### 5. Thanh Toán VNPay, Idempotency & Resilience
- **VNPay Sandbox & Refund:** Tạo URL thanh toán ký `HMAC-SHA512`, kiểm tra chữ ký callback, cập nhật trạng thái đơn vé/ghế và hỗ trợ hoàn tiền cho Admin.
- **Idempotent Webhook & State Guard:** Bảo vệ luồng `vnpayCallback`, `cancelBooking`, `refundPayment` chống xử lý trùng lặp (*Double-Processing*), kết hợp ràng buộc duy nhất `Booking ↔ Payment`.
- **Rate Limiting (Bucket4j) & Async Retry (Resilience4j):** Giới hạn tần suất request theo IP tại [`RateLimitFilter`](src/main/java/com/example/booking_film/ratelimit/RateLimitFilter.java) (trả `429` + `Retry-After`) và gửi email xác nhận bất đồng bộ qua `@Async` kết hợp Resilience4j `@Retry`.

---

## 🏗 KIẾN TRÚC HỆ THỐNG & LUỒNG ĐỒNG BỘ

### Kiến trúc tổng thể
```mermaid
flowchart TD
    Client["Client / Nginx / Swagger"] --> RateLimit["RateLimitFilter (Bucket4j)"]
    RateLimit --> Security["Spring Security (Stateless JWT)"]
    Security --> Controllers["REST Controllers"]

    subgraph Core["Spring Boot Core"]
        Controllers --> Services["Business Services"]
        Services --> JPA["Spring Data JPA"]
        Services --> RedisTpl["RedisTemplate (Lock & Cache)"]
        Services --> ESQuery["MovieSearchRepositoryCustomImpl"]
        Services --> STOMP["STOMP WebSocket Broker"]
        Services --> Mail["Async Mail (Resilience4j)"]
    end

    subgraph SyncPipeline["Event-Driven Sync Pipeline"]
        JPA -->|"Same TX: INSERT outbox_events"| MySQL[("MySQL 8.0 + Binlog")]
        MySQL -->|"CDC Binlog (Skip u,d)"| Debezium["Debezium Connect (EventRouter)"]
        Debezium -->|"Key = movieId"| Kafka["Kafka Cluster (3 Brokers KRaft)"]
        Kafka -->|"Non-Blocking Retry"| Consumer["MovieSyncConsumer"]
        Consumer -->|"Index / Delete"| ES[("Elasticsearch 9.4")]
        Consumer -->|"Clear Cache"| Redis[("Redis 7.2")]
    end

    ESQuery --> ES
    RedisTpl --> Redis
    Services --> VNPay["VNPay Gateway"]
    Services --> Cloudinary["Cloudinary CDN"]
    Mail -.-> SMTP["Gmail SMTP"]
```

---

## 🛠 CÔNG NGHỆ & CÔNG CỤ SỬ DỤNG

| Lĩnh vực | Công nghệ / Thư viện | Vai trò |
| :--- | :--- | :--- |
| **Core Framework** | **Java 21**, **Spring Boot 4.1.0** | Nền tảng ứng dụng REST API hiệu năng cao |
| **Database & ORM** | **MySQL 8.0**, **Spring Data JPA**, **Hibernate** | Lưu trữ quan hệ, `@Transactional`, Binlog CDC |
| **Search Engine** | **Elasticsearch 9.4.2**, **Spring Data Elasticsearch** | Tìm kiếm toàn văn tiếng Việt, fuzzy matching & scoring |
| **Messaging & CDC** | **Apache Kafka 3.9.2 (KRaft 3 Brokers)**, **Debezium 2.7.3** | Transactional Outbox Event Router & Non-blocking Retry |
| **Cache & Locking** | **Redis 7.2**, **Spring Data Redis**, **Lettuce** | Distributed Lock giữ ghế, Cache (`movies_filter`, `showtimes`...) |
| **Realtime** | **Spring WebSocket**, **STOMP + SockJS** | Cập nhật sơ đồ ghế trực tiếp |
| **Security & Docs** | **Spring Security**, **OAuth2 Resource Server (JWT)**, **Springdoc OpenAPI 3.2.1** | Xác thực RBAC (`ADMIN`, `STAFF`, `CUSTOMER`) & Swagger UI |
| **Resilience & 3P** | **Bucket4j 8.10**, **Resilience4j 2.2**, **VNPay**, **Cloudinary**, **JavaMail** | Rate limit, Retry SMTP, thanh toán & lưu trữ poster |
| **Testing & DevOps** | **JUnit 5**, **Mockito**, **Testcontainers (MySQL)**, **Docker Compose**, **GitHub Actions** | Unit/Integration tests, CI/CD tự động deploy & rollback |

---

## 📊 MÔ HÌNH DỮ LIỆU

```mermaid
erDiagram
    USERS ||--o{ BOOKINGS : "places"
    CINEMAS ||--|{ ROOMS : "contains"
    ROOMS ||--|{ SEATS : "has"
    ROOMS ||--|{ SHOWTIMES : "hosts"
    MOVIES ||--|{ SHOWTIMES : "screens"
    MOVIES }|--|{ GENRES : "belongs to"
    SHOWTIMES ||--|{ SEAT_SHOWTIMES : "allocates"
    SEATS ||--|{ SEAT_SHOWTIMES : "defined in"
    BOOKINGS ||--|{ BOOKING_SEATS : "includes"
    SEATS ||--|{ BOOKING_SEATS : "assigned to"
    BOOKINGS ||--o| PAYMENTS : "billed through"
    PROMOTIONS ||--o{ BOOKINGS : "discounts"

    USERS {
        Long id PK
        String email UK
        String password
        String full_name
        String role "ADMIN | STAFF | CUSTOMER"
        Boolean is_active
    }
    MOVIES {
        Long id PK
        String title
        Integer duration
        String age_rating "P | C13 | C16 | C18"
        String status "COMING_SOON | NOW_SHOWING | ENDED"
    }
    OUTBOX_EVENTS {
        String id PK
        String aggregate_type "movie"
        String aggregate_id
        String event_type "UPSERT | DELETE"
        JSON payload
        DateTime created_at
    }
    SHOWTIMES {
        Long id PK
        Long movie_id FK
        Long room_id FK
        DateTime start_time
        DateTime end_time
        Decimal base_price
    }
    BOOKINGS {
        Long id PK
        String booking_code UK
        Long user_id FK
        Long showtime_id FK
        Decimal total_amount
        String status "PENDING | PAID | CANCELLED | EXPIRED"
    }
    PAYMENTS {
        Long id PK
        Long booking_id FK
        String transaction_code
        String status "PENDING | SUCCESS | FAILED | REFUNDED"
    }
```

---

## 📡 TẬP LỆNH RESTFUL API

> **📘 Tài liệu API (Swagger UI & OpenAPI 3.0.3):**
> - **Swagger UI:** `http://ec2-16-179-11-232.ap-southeast-2.compute.amazonaws.com:8080/swagger-ui/index.html`
> - **File đặc tả:** [`src/main/resources/static/openapi.yaml`](src/main/resources/static/openapi.yaml) (phục vụ tại `/openapi.yaml`)
> - Khi thử các API cần xác thực trên Swagger UI, gọi `POST /api/auth/login` lấy `accessToken`, nhấn **Authorize** và dán vào `bearerAuth`.

Tất cả API đều trả về chuẩn [`ApiResponse`](src/main/java/com/example/booking_film/dto/response/ApiResponse.java):
```json
{
  "success": true,
  "message": "Thông điệp thành công",
  "data": { ... },
  "errors": null,
  "timestamp": "2026-12-14T20:00:00"
}
```

### 1. Xác thực & Tài khoản (`/api/auth`, `/api/users`)
- `POST /api/auth/register` : Đăng ký tài khoản khách hàng mới.
- `POST /api/auth/login` : Đăng nhập, trả về `accessToken`, `refreshToken` và thông tin `user`.
- `POST /api/auth/refresh` : Cấp lại `accessToken` từ `refreshToken`.
- `GET /api/users/me` / `PUT /api/users/me` / `PUT /api/users/me/password` : Xem, cập nhật hồ sơ và đổi mật khẩu cá nhân.
- `GET /api/users`, `GET /api/users/{id}`, `PUT /api/users/{id}/role`, `PUT /api/users/{id}/status`, `DELETE /api/users/{id}` *(Admin)* : Quản trị tài khoản và phân quyền.

### 2. Phim & Thể loại (`/api/movies`, `/api/genres`)
- `GET /api/genres` : Lấy danh sách thể loại phim.
- `POST /api/genres`, `PUT /api/genres/{id}`, `DELETE /api/genres/{id}` *(Admin)* : Quản lý thể loại (`updateGenre` đồng bộ lại các phim liên quan qua Outbox).
- `GET /api/movies` : Tìm kiếm toàn văn trên Elasticsearch (`search`, `status`: `COMING_SOON` | `NOW_SHOWING` | `ENDED`, `page`, `size`, `sortBy`, `direction`).
- `GET /api/movies/now-showing`, `GET /api/movies/coming-soon`, `GET /api/movies/{id}`, `GET /api/movies/{id}/showtimes` : Xem phim theo trạng thái, chi tiết phim và lịch chiếu gom theo rạp.
- `POST /api/movies`, `PUT /api/movies/{id}`, `DELETE /api/movies/{id}`, `PUT /api/movies/{id}/poster`, `POST /api/movies/reindex` *(Admin)* : Quản trị phim, upload poster Cloudinary và đồng bộ lại toàn bộ phim sang Elasticsearch.

### 3. Rạp, Phòng, Suất chiếu & Ghế (`/api/cinemas`, `/api/rooms`, `/api/showtimes`, `/api/seats`)
- `GET /api/cinemas`, `GET /api/cinemas/{id}`, `POST /api/cinemas`, `PUT /api/cinemas/{id}`, `DELETE /api/cinemas/{id}` : Quản lý và tra cứu rạp theo `city`.
- `POST /api/cinemas/{cinemaId}/rooms`, `GET /api/cinemas/{cinemaId}/rooms`, `PUT /api/rooms/{id}`, `DELETE /api/rooms/{id}` : Quản lý phòng chiếu.
- `GET /api/showtimes`, `GET /api/showtimes/{id}`, `GET /api/showtimes/{id}/seats` : Tra cứu suất chiếu và lấy sơ đồ ghế (`AVAILABLE`, `HELD`, `BOOKED`).
- `POST /api/showtimes`, `PUT /api/showtimes/{id}`, `DELETE /api/showtimes/{id}` *(Admin)* : Tạo/cập nhật/hủy suất chiếu.
- `POST /api/seats/hold` *(Authenticated)* & `WS /ws` : Phát sự kiện cập nhật trạng thái ghế realtime qua STOMP.

### 4. Đặt vé, Khuyến mãi & Thanh toán (`/api/bookings`, `/api/promotions`, `/api/payments`)
- `POST /api/bookings` *(Authenticated)* : Đặt vé & khóa ghế bằng Redis Distributed Lock trong 15 phút.
- `GET /api/bookings/me`, `GET /api/bookings/{id}`, `PUT /api/bookings/{id}/cancel` *(Authenticated)* : Xem lịch sử, chi tiết và hủy vé chưa thanh toán.
- `GET /api/bookings`, `GET /api/bookings/code/{bookingCode}`, `PUT /api/bookings/{id}/checkin` *(Staff / Admin)* : Tra cứu và check-in vé tại rạp.
- `GET /api/promotions/active`, `POST /api/promotions/apply` : Xem và áp dụng mã khuyến mãi.
- `POST /api/payments` *(Authenticated)* : Tạo giao dịch thanh toán VNPay và nhận `redirectUrl`.
- `GET /api/payments/vnpay/callback` : Callback xác thực chữ ký `HMAC-SHA512` từ VNPay.
- `POST /api/payments/{id}/refund` *(Admin)* : Hoàn tiền giao dịch VNPay.

---

## 🧪 CHIẾN LƯỢC KIỂM THỬ

```
src/test/
├── resources/application.properties       # Tắt initial sync ES & Kafka listener khi test
└── java/com/example/booking_film/
    ├── BookingFilmApplicationTests.java   # Smoke test context + Swagger/OpenAPI endpoints
    ├── service/                           # Unit Tests (Mockito + JUnit 5)
    │   ├── AuthServiceImplTest.java
    │   ├── CinemaServiceImplTest.java
    │   ├── GenreServiceImplTest.java
    │   ├── PromotionServiceImplTest.java
    │   └── UserServiceImplTest.java
    ├── util/
    │   ├── HmacUtilTest.java
    │   └── ShowtimeUtilTest.java
    ├── ratelimit/
    │   └── RateLimitTest.java
    └── integration/                       # Integration Tests (Testcontainers MySQL 8.0)
        ├── BaseIntegrationTest.java
        ├── DockerAvailableCondition.java  # Tự skip an toàn nếu môi trường không có Docker
        ├── AuthIntegrationTest.java
        ├── CinemaIntegrationTest.java
        ├── GenreIntegrationTest.java
        └── SwaggerIntegrationTest.java
```

### Lệnh chạy kiểm thử:
```bash
# Chạy toàn bộ test suite (Unit + Integration với Testcontainers)
mvn test

# Chỉ chạy Unit Test
mvn test -Dtest="*Test"

# Chỉ chạy Integration Test (cần bật Docker)
mvn test -Dtest="*IntegrationTest"
```

---

## ⚙️ HẠ TẦNG DOCKER & CI/CD AUTO-ROLLBACK

- **[`Dockerfile`](Dockerfile):** Multi-stage build (Maven + Eclipse Temurin 21 → JRE 21 Alpine), chạy bằng non-root user `spring:spring`, tối ưu bộ nhớ container (`-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0`).
- **[`docker-compose.yaml`](docker-compose.yaml):** Khởi chạy đồng bộ toàn bộ stack trên mạng `booking-net` gồm: `mysql:8.0` (bật binlog CDC), `redis:7.2-alpine`, `elasticsearch:9.4.2`, cụm 3 broker `apache/kafka:3.9.2` (`kafka-1`, `kafka-2`, `kafka-3` chạy KRaft), `debezium/connect:2.7.3.Final`, và `app` (port `8080`).
- **[`ci.yml`](.github/workflows/ci.yml) & [`cd.yml`](.github/workflows/cd.yml):**
  - Khi push lên nhánh `main`, CI thực hiện build (`mvn package -DskipTests`), chạy `mvn test`, build và push Docker image lên Docker Hub theo `github.sha`.
  - CD tự động copy `docker-compose.yaml` và `.env` (từ `APP_ENV_FILE` secret) lên server AWS EC2 qua SCP, pull image mới, kiểm tra health endpoint `http://localhost:8080/openapi.yaml` và **tự động rollback về `.last_good_tag`** nếu bản deploy mới không healthy.

---

## 💻 HƯỚNG DẪN CÀI ĐẶT & KHỞI CHẠY

### 1. Yêu cầu môi trường
- **Java Development Kit (JDK) 21** trở lên.
- **Maven 3.9+**
- **Docker** và **Docker Compose**.

### 2. Khởi chạy toàn bộ hạ tầng & ứng dụng bằng Docker Compose
1. Tạo file `.env` ở thư mục gốc (hoặc cấu hình `src/main/resources/application.properties` cho môi trường local):
   ```env
   DB_PASSWORD=123456
   IMAGE_TAG=latest
   VNPAY_RETURN_URL=http://localhost:8080/api/payments/vnpay/callback
   ```
2. Khởi chạy toàn bộ dịch vụ:
   ```bash
   git clone https://github.com/ungvantri91/booking-film.git
   cd booking-film
   docker compose up -d --build
   ```
3. Đăng ký **Debezium MySQL Outbox Connector** một lần sau khi container `booking-film-debezium` sẵn sàng ở cổng `8083`:
   ```bash
   curl -i -X POST -H "Accept:application/json" -H "Content-Type:application/json" \
     http://localhost:8083/connectors \
     -d @debezium/register-mysql-outbox-connector.json
   ```
4. Sau khi khởi động xong:
   - API Server & Swagger UI: `http://localhost:8080/swagger-ui/index.html`
   - Elasticsearch: `http://localhost:9200`
   - Debezium Connect API: `http://localhost:8083/connectors`

### 3. Chạy Backend trực tiếp ở chế độ Local Development
```bash
# 1. Dựng hạ tầng (MySQL, Redis, Elasticsearch, 3 Kafka brokers, Debezium)
docker compose up -d mysql redis elasticsearch kafka-1 kafka-2 kafka-3 debezium

# 2. Chạy ứng dụng Spring Boot
mvn spring-boot:run
```

---

## 🛡 BẢO MẬT & BEST PRACTICES

1. **Xác thực Không Trạng Thái (Stateless JWT):** Ký token `HMAC-SHA512` qua Nimbus JOSE+JWT, phân quyền chặt chẽ theo `CUSTOMER`, `STAFF`, `ADMIN` trong [`SecurityConfig`](src/main/java/com/example/booking_film/config/SecurityConfig.java).
2. **Non-root Container & Secrets Hygiene:** Image chạy bằng user `spring`, cấu hình nhạy cảm (`src/main/resources/application.properties`, `.env`) được tách khỏi Git và truyền qua environment / GitHub Secrets.
3. **Mã hóa Mật khẩu & Chữ ký Thanh toán:** Mật khẩu hash bằng `BCrypt`, toàn bộ giao dịch VNPay kiểm tra chữ ký `HMAC-SHA512` hai chiều.
4. **Chuẩn hóa Ngoại lệ:** [`GlobalExceptionHandler`](src/main/java/com/example/booking_film/globalexceptionhandler/GlobalExceptionHandler.java) xử lý tập trung, không làm lộ stack trace ra client.
5. **Đảm Bảo Nhất Quán Dữ Liệu Phân Tán:** Kết hợp Redis Distributed Lock (giữ ghế), Idempotent State Guard (VNPay callback/hoàn tiền), và Transactional Outbox + Debezium + Non-Blocking Retry DLT (đồng bộ MySQL ↔ Elasticsearch).

---

## 👤 TÁC GIẢ & LIÊN HỆ
- **Họ và tên:** Ung Văn Trí
- **Email:** ungvantri91@gmail.com
- **GitHub:** [@ungvantri](https://github.com/ungvantri)
- **Dự án:** [Booking Film System](https://github.com/ungvantri/booking-film)
