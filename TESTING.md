# Online Banking System — Testing Guide

> **Base URL:** `http://localhost:8084/`  
> *(JDBC implementation and database + BCrypt + JWT authentication are implemented. Register via `/customer/register`, log in via `/customer/login` to get a JWT, and pass `Authorization: Bearer <token>` on protected endpoints.)*

---

## Customer Endpoints

### 1. Register a New Customer (Public)
- **Endpoint:** `POST /customer/register`
- **Description:** For creating/registering a new customer (hashes password with BCrypt).
- **Example JSON:**
  ```json
  {
    "username": "billGates",
    "password": "bill@123",
    "balance": 0.0,
    "serviceRequests": []
  }
  ```

### 2. Customer Login (Public — Returns JWT)
- **Endpoint:** `POST /customer/login`
- **Description:** Verifies credentials against the database and returns a signed JWT token.
- **Example JSON:**
  ```json
  {
    "username": "billGates",
    "password": "bill@123"
  }
  ```

### 2. Delete a Customer
- **Endpoint:** `DELETE /customer/delete/{customerId}`
- **Description:** For deleting a customer account along with customer history.

### 3. Get Customer by ID
- **Endpoint:** `GET /customer/id/{customerId}`
- **Description:** For getting data of a specific customer.
- **Example JSON** *(with new balance to be updated)*:
  ```json
  {
    "username": "billGates",
    "password": "bill@123",
    "balance": 100.0,
    "serviceRequests": []
  }
  ```

### 4. Update Customer's Password
- **Endpoint:** `PUT /customer/id/{customerId}/password`
- **Description:** To allow the customer to update their password by sending `oldPassword` and `newPassword` in the JSON request body (keeping passwords out of URL paths/logs).
- **Example JSON:**
  ```json
  {
    "oldPassword": "currentPassword",
    "newPassword": "newPassword"
  }
  ```
- **Troubleshooting Note:**
  - **Problem:** Password update returned `404 Not Found` even when the correct `oldPassword` was provided.
  - **Cause:** `checkCustomerPassword()` in `customerDAOJDBCImplementation` compared `savedHash.equals(passwordEncoder.encode(currentPassword))`. Because BCrypt generates a new random seed on every `encode()` call, the two hashes never matched.
  - **Solution:** Use `passwordEncoder.matches(currentPassword, savedHash)` instead, which extracts the original seed from `savedHash` and verifies the password properly.

### 5. Deposit Money
- **Endpoint:** `PUT /customer/deposit/{customerId}`
- **Description:** For updating details to `Deposits.json` and `CustomerDetails.json` (or MySQL tables) during deposit.
- **Example JSON** *(with new deposit in the bank)*:
  ```json
  {
    "customerId": 7,
    "depositAmount": 110.0
  }
  ```
- **Troubleshooting Notes:**
  - **Problem (File Implementation):** Deposit was happening only half—`CustomerDetails.json` got the new balance, but the deposit was not getting recorded in `Deposits.json`.  
    **Solution:** Old data was not removed from `Deposits.json`, which caused a JSON format mismatch issue with the new deposit format. Remove old data when doing this.
  - **Problem (JDBC Implementation):** Deposit was getting added to the `Customer` table in MySQL, but not being added to the `Deposit` table.  
    **Solution:** `customerId` was not set on the `Customer` object returned by `getCustomerById()`.

### 6. Withdraw Money
- **Endpoint:** `PUT /customer/withdraw/{customerId}`
- **Description:** For updating details to `Withdrawals.json` and `CustomerDetails.json` (or MySQL tables) during withdrawal.
- **Example JSON** *(with new withdrawal from the bank)*:
  ```json
  {
    "username": "billGates",
    "withdrawalAmount": 10.0
  }
  ```

### 7. Create a Loan Request
- **Endpoint:** `POST /customer/request/loan/{customerId}`
- **Description:** To allow the customer to create a loan request.
- **Example JSON:**
  ```json
  {
    "type": "Loan",
    "amount": 1234.0
  }
  ```

### 8. Create a Credit Card Request
- **Endpoint:** `POST /customer/request/creditcard/{customerId}`
- **Description:** To allow the customer to create a credit card request.
- **Example JSON:**
  ```json
  {
    "type": "CreditCard",
    "amount": 12344.0
  }
  ```

---

## Admin Endpoints

### 1. View All Customers
- **Endpoint:** `GET /admin/customerDetails`
- **Description:** To get details of all the customers.

### 2. View All Deposits
- **Endpoint:** `GET /admin/deposits`
- **Description:** To get deposit history of the bank.

### 3. View All Withdrawals
- **Endpoint:** `GET /admin/withdrawals`
- **Description:** To get withdrawal history of the bank.

> **Troubleshooting Note:** While testing the approval/rejection endpoints, an error occurred because `implements AdminDAO` was missing on the JDBC implementation. Make sure the DAO class implements `AdminDAO`.

### 4. Approve a Request
- **Endpoint:** `PUT /admin/approve/{customerId}/{requestType}/{requestId}`
- **Description:** Approves a loan or credit card request. Changes reflect in the respective requests file / database table. *(Pass `requestType` as a string with no quotes, e.g., `Loan` or `CreditCard`.)*

### 5. Reject a Request
- **Endpoint:** `PUT /admin/reject/{customerId}/{requestType}/{requestId}`
- **Description:** Rejects a loan or credit card request. Changes reflect in the respective requests file / database table. *(Pass `requestType` as a string with no quotes, e.g., `Loan` or `CreditCard`.)*
- **Troubleshooting Note (Approve / Reject):**
  - **Problem:** Calling approve or reject returned `400 Bad Request` (`"Request or Customer not found."`) even right after creating a loan or credit card request.
  - **Cause:** MySQL assigned an `AUTO_INCREMENT` `requestId` (e.g., `5`), while `new serviceRequest(...)` in Java returned an in-memory counter (`1`) because `createLoanRequest()` and `createCreditCardRequest()` in `customerDAOJDBCImplementation` did not read the generated key back from MySQL.
  - **Solution:** Pass `Statement.RETURN_GENERATED_KEYS` to `conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)` when inserting into `serviceRequest` and call `req.setRequestId(keys.getLong(1))` from `ps.getGeneratedKeys()` so the returned `requestId` matches MySQL.

---

## Automated Tests (`src/test/java/com/banking/OnlineBankingSystem/`)

**Prerequisite:** Start your MySQL server first (if using WSL: `wsl -u root service mysql start`) and make sure the `bankingdb` schema from `src/main/resources/create.sql` is loaded.

The project includes automated JUnit 5 tests that can be run from your IDE:

1. **`BankingApiEndpointsTests.java`** *(Spring Boot `@SpringBootTest` + `MockMvc` Integration Tests)*
   - `unauthenticatedRequestReturns401`: Verifies an unauthenticated `GET /` request is rejected with `401 Unauthorized`.
   - `wrongPasswordReturns401`: Seeds a user in MySQL and verifies `GET /` with a wrong Basic Auth password is rejected with `401 Unauthorized`.
   - `authenticatedGreetWithDatabaseBcryptUserSucceeds`: Seeds a user in MySQL (`User` table) with a BCrypt-hashed password and verifies `GET /` with valid Basic Auth returns `200 OK`.
   - `registerLoginAndAccessProtectedEndpointWithJwt`: Registers a customer via `POST /customer/register` (no auth), logs in via `POST /customer/login` to receive a signed JWT, and accesses `GET /` and `GET /customer/id/{customerId}` using `Authorization: Bearer <token>`.
   - `demoFileCustomerAndAdminEndpointsFlow`: Runs the full Customer + Admin lifecycle end-to-end (`POST /customer/register` → `GET /customer/id/{id}` → `PUT` password change + login with new password → `PUT` deposit → `PUT` withdraw → `POST` loan & credit card requests → `PUT /admin/approve` & `PUT /admin/reject` → `GET /admin/customerDetails`, `/admin/deposits`, `/admin/withdrawals` → `DELETE /customer/delete/{id}`), cleaning up seeded test records in `@AfterEach`.

2. **`CustomerServiceTests.java`** *(Service-Layer Test)*
   - `createLoanAndCreditCardRequestsForCustomer`: Calls `customerService` with `customerDAOJDBCImplementation` to create a customer and submit both a `Loan` request and a `CreditCard` request.

3. **`OnlineBankingSystemApplicationTests.java`** *(Context Load Test)*
   - `contextLoads`: Verifies the Spring Boot application context starts up cleanly without configuration errors.

---

## Security Design Note: Why `UserPrincipal` Is Used Alongside `User`

- **Your `User` class is for your banking app:** It holds the core details stored in your database (`userId`, `username`, `password`, `role`) and acts as the base template for `Customer` and `Admin`.
- **`UserPrincipal` is a translator for Spring Security:** Spring Security doesn't know what your custom `User` class is—it only knows how to talk to its own built-in `UserDetails` format when checking passwords and permissions.
- **Why not just merge them?**
  - Keeping them separate keeps your banking classes clean and focused on banking, without mixing in Spring Security's login rules.
  - Because `Customer` and `Admin` are built on top of `User` and get sent back as JSON in API responses, keeping security-only checks out of `User` prevents extra security fields from leaking into your API responses.
- **How they work together:** When someone logs in, `userDAO` fetches your `User` from MySQL, and `MyUserDetailsService` simply wraps it inside `UserPrincipal`—like putting your `User` inside an envelope that Spring Security knows how to read, without copying any data.

