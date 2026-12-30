# Online Banking System

## Users

- **Customer**
- **Admin**

---

## Features



## Setup & Configuration

1. **Create the MySQL database:**
   Run [create.sql](src/main/resources/create.sql) in MySQL to create the `bankingdb` schema and tables.
2. **Configure local credentials (ignored by Git):**
   - Copy `src/main/resources/application.properties.example` to `src/main/resources/application.properties`.
   - Set your MySQL credentials (`spring.datasource.url`, `spring.datasource.username`, `spring.datasource.password`) and a strong `jwt.secret`.
   - *(Alternatively, you can provide `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` as environment variables.)*
3. **Run the application:**
   Start `OnlineBankingSystemApplication` (runs on `http://localhost:8084`).

## Authentication & Security

- **Stateless Spring Security 6** with `BCryptPasswordEncoder` password hashing and MySQL-backed user lookup (`userDAO` + `MyUserDetailsService` + `UserPrincipal`).
- **JWT Authentication (`jjwt`):** Register via `POST /customer/register` and log in via `POST /customer/login` to receive a signed JWT, then send `Authorization: Bearer <token>` to access protected endpoints.
- See [TESTING.md](TESTING.md) for full endpoint examples and automated test details.

## API endpoints used for customer related data and services.

- **POST** - `/customer/register` - for creating/registering a new customer.

- **POST** - `/customer/login` - for authenticating a customer and receiving a JWT token.

- **DELETE** - `/customer/delete/{customerId}` - for deleting a customer account along with customer history.








---








- **Mitansh Shringi** — Handled the Controller and Service components of the Admin.

- **Muawiyah Surve** — Handled the logic of sending loanRequest and creditCardrequests.

- **Anish Nagubandi** — Handled the Model part and the Controller, Service parts of the Customer.

---

## Storage & Architecture Evolution

- **v1 (Initial):** Started with the JSON file implementations (`customerDAOFileImplementation`, `AdminDAOFileImplementation`).
- **v2 (Interchangeable Storage):** Added MySQL JDBC implementations (`customerDAOJDBCImplementation`, `AdminDAOJDBCImplementation`) behind the `customerDAO` and `AdminDAO` interfaces so either file or database storage could be swapped using `@Primary`.
- **Latest Version (Database + BCrypt + JWT):** Added BCrypt password hashing and JWT authentication (`userDAO`, `MyUserDetailsService`, `JWTService`, `JwtFilter`), which are built specifically for the MySQL database implementation (now the active `@Primary` backend).

## Legacy JSON Files (v1)





