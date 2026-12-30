# Online Banking System

## Users

- **Customer** (Multi-customer type)
- **Admin**


## Features

### 1) Customer banking services
- customer can check his balance.
- customer can do a deposit.
- customer can do a withdrawal (This depends on the amount the customer has in the account).
- customer can send a loan request asking for a loan.
- customer can send a creditcard request asking for a specific amount.

### 2) Admin management services
- admin can check the following:
  - customer details list of the bank.
  - deposits made in the bank.
  - withdrawals made from bank accounts in the bank.
- admin can approve or reject the following:
  - loan requests.
  - credit card requests asking for a specific amount.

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

- **GET** - `/customer/customerDetails` - for getting data of all customers.

- **GET** - `/customer/id/{customerId}` - for getting data of a specific customer.

- **PUT** - `/customer/id/{customerId}` - for updating details to customerDetails.json.

- **PUT** - `/customer/deposit/{customerId}` - for updating details to deposits.json and customer details.json during deposit.

- **PUT** - `/customer/withdraw/{customerId}` - for updating details to withdrawals.json and customer details.json during withdrawal.

- **POST** - `/customer/request/loan/{customerId}` - to allow the customer to create a loan request.

- **POST** - `/customer/request/creditcard/{customerId}` - to allow the customer to create a credit card request.

---

## API endpoints used for admin services.

- **GET** - `/admin/customerDetails` - to get details of all the customers.

- **GET** - `/admin/deposits` - to get deposit history of the bank.

- **GET** - `/admin/withdrawals` - to get withdrawal history of the bank.

- **PUT** - `/admin/approve/{customerId}/{requestType}/{requestId}` - it approves a loan or credit card request (changes reflect in respective requests.json file and customerdetails.json file) (pass requestType as a string with no quotes).

- **PUT** - `/admin/reject/{customerId}/{requestType}/{requestId}` - it rejects a loan or a credit card request (changes reflect in respective requests.json file and customerdetails.json file) (pass requestType as a string with no quotes).

## Collaborators and Contributions

- **Mitansh Shringi** — Handled the Controller and Service components of the Admin.

- **Muawiyah Surve** — Handled the logic of sending loanRequest and creditCardrequests.

- **Anish Nagubandi** — Handled the Model part and the Controller, Service parts of the Customer.

---

## Storage & Architecture Evolution

- **v1 (Initial):** Started with the JSON file implementations (`customerDAOFileImplementation`, `AdminDAOFileImplementation`).
- **v2 (Interchangeable Storage):** Added MySQL JDBC implementations (`customerDAOJDBCImplementation`, `AdminDAOJDBCImplementation`) behind the `customerDAO` and `AdminDAO` interfaces so either file or database storage could be swapped using `@Primary`.
- **Latest Version (Database + BCrypt + JWT):** Added BCrypt password hashing and JWT authentication (`userDAO`, `MyUserDetailsService`, `JWTService`, `JwtFilter`), which are built specifically for the MySQL database implementation (now the active `@Primary` backend).

## Legacy JSON Files (v1)

- **CustomerDetails.json** — to store details of the customer.

- **Deposits.json** — to store deposits made in the bank.

- **Withdrawals.json** — to store withdrawal history of the bank.

- **LoanRequests.json** — to store loan requests.

- **CreditCardRequests.json** — to store requests regarding credit card amount withdrawal.

## Demo video
- `https://1drv.ms/v/c/cbfad922f512e4f1/IQCxQNU3AjEJSbunf8RlAFCaATIithbz6C5ljlMyZ92mdkk?e=xlZTgM`
