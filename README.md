# Online Banking System

A Spring Boot–based **Online Banking System** that supports two user roles: **Customer** and **Admin**.  
The project is structured using a clean 4-layer architecture (**Model, Controller, Service, DAO**) and uses **JDBC with MySQL** alongside **Spring Security 6 (BCrypt + JWT)**.

---

## Users

- **Customer**
- **Admin**

---

## Features

### Customer Services
- Register a new customer account (`POST /customer/register`)
- Log in and obtain a JWT token (`POST /customer/login`)
- View customer details by ID
- Delete customer account
- Update account password
- Deposit money
- Withdraw money (with balance checks)
- Raise loan requests
- Raise credit card requests

### Admin Services
- View all customer details
- View deposit history
- View withdrawal history
- Approve loan/credit card requests
- Reject loan/credit card requests

---

## Architecture & Evolution

This project follows a **4-layer architecture**:

1. **Model** – Entity/data classes (`User`, `Customer`, `Admin`, `Deposit`, `Withdraw`, `serviceRequest`, `UserPrincipal`)
2. **Controller** – REST API handling (`customerController`, `AdminController`, `loginController`)
3. **Service** – Business logic, authentication, and JWT handling (`customerService`, `AdminService`, `MyUserDetailsService`, `JWTService`)
4. **DAO** – Data access and database operations (`customerDAOJDBCImplementation`, `AdminDAOJDBCImplementation`, `userDAO`, `databaseConnection`)

### Storage & Security Evolution
- **v1 (Initial):** Started with the JSON file implementations (`customerDAOFileImplementation`, `AdminDAOFileImplementation`).
- **v2 (Interchangeable Storage):** Added MySQL JDBC implementations (`customerDAOJDBCImplementation`, `AdminDAOJDBCImplementation`) behind the `customerDAO` and `AdminDAO` interfaces so either file or database storage could be swapped using `@Primary`.
- **Latest Version (Database + BCrypt + JWT):** Added BCrypt password hashing and stateless JWT authentication (`userDAO`, `MyUserDetailsService`, `JWTService`, `JwtFilter`), built specifically for the active `@Primary` MySQL JDBC backend.

---

## Authentication & Security

- **Stateless Spring Security 6** with `BCryptPasswordEncoder` password hashing and MySQL-backed user lookup (`userDAO` + `MyUserDetailsService` + `UserPrincipal`).
- **JWT Authentication (`jjwt`):** Register via `POST /customer/register` and log in via `POST /customer/login` to receive a signed JWT, then send `Authorization: Bearer <token>` to access protected endpoints.

---

## Tech Stack

- Java 21
- Spring Boot 3.5.8
- Spring Security 6 & `jjwt`
- Maven
- JDBC & MySQL
- JUnit 5 & MockMvc
- Lombok

---

## Setup & Run

### 1) Prerequisites
- Java 21
- Maven 3.8+
- MySQL 8+

### 2) Clone Repository
```bash
git clone https://github.com/anishnagubandi/Online_Banking_System_sem_3_project.git
cd Online_Banking_System_sem_3_project
```

### 3) Start MySQL (Migrations Run Automatically via Flyway)
- Make sure your MySQL server is running first (if using WSL: `wsl -u root service mysql start`).
- **You do not need to run `.sql` files manually anymore.** On startup, Flyway automatically creates `bankingdb` (via `?createDatabaseIfNotExist=true`) and runs versioned migrations from `src/main/resources/db/migration/` without wiping existing data.
- **Adding future migrations:** Place new `.sql` files in `src/main/resources/db/migration/` using Flyway's required naming format `V<version>__<description>.sql` (capital `V` and **two** underscores `__`, e.g., `V1__create_v1.sql`, `V2__add_column.sql`).
- *(The original manual script is still kept in `src/main/resources/create.sql` for reference.)*

### 4) Configure Local Credentials (Ignored by Git)
- Copy `src/main/resources/application.properties.example` to `src/main/resources/application.properties`.
- Set your MySQL credentials (`spring.datasource.url`, `spring.datasource.username`, `spring.datasource.password`) and a strong `jwt.secret`.
- *(Alternatively, you can provide `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` as environment variables—`databaseConnection.java` reads from both without hardcoding secrets.)*

### 5) Build, Test, and Run
```bash
./mvnw test
./mvnw spring-boot:run
```

Base URL:  
`http://localhost:8084/`

---

## API Endpoints

### Customer APIs

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| POST | `/customer/register` | Public | Register a new customer (BCrypt password) |
| POST | `/customer/login` | Public | Authenticate customer and return a JWT token |
| DELETE | `/customer/delete/{customerId}` | JWT / Basic | Delete customer account and history |
| GET | `/customer/id/{customerId}` | JWT / Basic | Get customer details by ID |
| PUT | `/customer/id/{customerId}/password` | JWT / Basic | Update customer password (JSON body) |
| PUT | `/customer/deposit/{customerId}` | JWT / Basic | Deposit money |
| PUT | `/customer/withdraw/{customerId}` | JWT / Basic | Withdraw money |
| POST | `/customer/request/loan/{customerId}` | JWT / Basic | Create loan request |
| POST | `/customer/request/creditcard/{customerId}` | JWT / Basic | Create credit card request |

### Admin APIs

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| GET | `/admin/customerDetails` | JWT / Basic | Get all customer details |
| GET | `/admin/deposits` | JWT / Basic | Get deposit history |
| GET | `/admin/withdrawals` | JWT / Basic | Get withdrawal history |
| PUT | `/admin/approve/{customerId}/{requestType}/{requestId}` | JWT / Basic | Approve loan/credit card request |
| PUT | `/admin/reject/{customerId}/{requestType}/{requestId}` | JWT / Basic | Reject loan/credit card request |

---

## Testing

For detailed API endpoint testing notes, sample JSON payloads, and automated `MockMvc` test descriptions, refer to [TESTING.md](TESTING.md).

### Continuous Integration (GitHub Actions)
- [ci.yml](.github/workflows/ci.yml) automatically spins up a MySQL 8.0 service, configures `application.properties` from `application.properties.example`, runs Flyway migrations, and executes `./mvnw test` on every push and pull request to `main`/`master`.

---

## Deployment, Health Checks & Logging

- **Health Check:** `GET /actuator/health` (public, no login required) returns `{"status": "UP"}` when the application and MySQL database are reachable.
- **Packaging as a Runnable JAR:**
  ```bash
  ./mvnw package
  java -jar target/OnlineBankingSystem-0.0.1-SNAPSHOT.jar
  ```
- **Logging:** Configured via `logging.level.root` and `logging.level.com.banking.OnlineBankingSystem` in `application.properties`.

---

## Operational Limitations & Future Improvements

> *This is a portfolio project developed on top of my Semester 3 academic project to practice Spring Boot, JDBC, Spring Security, and CI—not a live production banking service.*

- **In-memory JWT signing key:** `JWTService` generates a new random key on startup, so issued tokens become invalid if the server restarts (moving to `@Value("${jwt.secret}")` would persist tokens across restarts).
- **Direct JDBC connections in DAOs:** `databaseConnection` opens a new `DriverManager` connection per operation; migrating DAOs to Spring's HikariCP `DataSource` connection pool is a planned future improvement.
- **Floating-point balances in Java:** MySQL uses `DECIMAL(10,2)`, while Java models still use `double` (switching Java models to `BigDecimal` would avoid rounding edge cases).
- **Additional security features not yet added:**
  - *Rate limiting:* Nothing currently blocks someone from sending repeated login guesses to `/customer/login`.
  - *Token logout/revocation:* Once a JWT is issued, it stays valid until its 30-minute expiration (there is no logout blacklist to cancel a token early).
  - *HTTPS encryption:* The server runs over plain HTTP (`localhost:8084`); HTTPS would be added via Spring Boot or a reverse proxy (like Nginx) when hosted publicly.
- **No frontend UI yet:** Currently exposes a REST API only (tested via Postman and `MockMvc`); a web frontend can be added later.

---

## Collaborators

- **Mitansh Shringi** — Admin Controller and Service components  
- **Muawiyah Surve** — Loan and Credit Card request logic  
- **Anish Nagubandi** — Model layer, Customer Controller/Service components, JDBC integration, and Spring Security (BCrypt + JWT)

---

## Demo Video (Old JSON-Only Version)

The following demo was recorded for the **earlier file-based implementation (JSON storage only)**, before JDBC + MySQL and Spring Security integration:

`https://1drv.ms/v/c/cbfad922f512e4f1/IQCxQNU3AjEJSbunf8RlAFCaATIithbz6C5ljlMyZ92mdkk?e=xlZTgM`
