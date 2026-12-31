package com.banking.OnlineBankingSystem;

import com.banking.OnlineBankingSystem.DAO.customerDAO;
import com.banking.OnlineBankingSystem.DAO.databaseConnection;
import com.banking.OnlineBankingSystem.DAO.userDAO;
import com.banking.OnlineBankingSystem.model.Customer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Automated MockMvc tests covering the endpoints documented in DemoFile
 * as well as Spring Security (database + BCrypt) authentication.
 *
 * Requires MySQL (bankingdb) to be running with the schema from create.sql.
 */
@SpringBootTest
@AutoConfigureMockMvc
class BankingApiEndpointsTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private customerDAO customerDAO;

    @Autowired
    private userDAO userDAO;

    @Autowired
    private ObjectMapper objectMapper;

    private final List<Long> createdCustomerIds = new ArrayList<>();
    private final List<Integer> createdAdminUserIds = new ArrayList<>();

    @AfterEach
    void cleanupTestCustomers() {
        for (Long id : createdCustomerIds) {
            try {
                if (customerDAO.isCustomerValid(id)) {
                    customerDAO.deleteCustomer(id);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        createdCustomerIds.clear();

        if (!createdAdminUserIds.isEmpty()) {
            databaseConnection db = new databaseConnection();
            try (Connection conn = db.createConnection()) {
                for (Integer userId : createdAdminUserIds) {
                    try (PreparedStatement psAdmin = conn.prepareStatement("DELETE FROM Admin WHERE userId = ?");
                            PreparedStatement psUser = conn.prepareStatement("DELETE FROM User WHERE userId = ?")) {
                        psAdmin.setInt(1, userId);
                        psAdmin.executeUpdate();
                        psUser.setInt(1, userId);
                        psUser.executeUpdate();
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
            createdAdminUserIds.clear();
        }
    }

    private String basicAuth(String username, String rawPassword) {
        String token = Base64.getEncoder()
                .encodeToString((username + ":" + rawPassword).getBytes(StandardCharsets.UTF_8));
        return "Basic " + token;
    }

    private long createSeedCustomer(String username, String rawPassword) throws Exception {
        Customer seed = new Customer(username, rawPassword);
        customerDAO.createCustomer(seed);
        long dbCustomerId = findCustomerIdByUsername(username);
        if (dbCustomerId > 0) {
            createdCustomerIds.add(dbCustomerId);
        }
        return dbCustomerId;
    }

    private void createSeedAdmin(String username, String rawPassword) throws Exception {
        databaseConnection db = new databaseConnection();
        String hashedPassword = new BCryptPasswordEncoder(12).encode(rawPassword);
        try (Connection conn = db.createConnection()) {
            int userId = userDAO.createUser(conn, username, hashedPassword, "Admin");
            if (userId > 0) {
                try (PreparedStatement ps = conn.prepareStatement("INSERT INTO Admin(userId) VALUES(?)")) {
                    ps.setInt(1, userId);
                    ps.executeUpdate();
                }
                createdAdminUserIds.add(userId);
            }
        }
    }

    private long findCustomerIdByUsername(String username) throws Exception {
        databaseConnection db = new databaseConnection();
        String sql = "SELECT c.customerId FROM Customer c JOIN User u ON c.userId = u.userId WHERE u.username = ?";
        try (Connection conn = db.createConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong("customerId");
                }
            }
        }
        return -1;
    }

    @Test
    void unauthenticatedRequestReturns401() throws Exception {
        System.out.println("[TEST] unauthenticatedRequestReturns401: sending GET / without auth");
        mockMvc.perform(get("/"))
                .andExpect(status().isUnauthorized());
        System.out.println("[PASS] unauthenticatedRequestReturns401");
    }

    @Test
    void wrongPasswordReturns401() throws Exception {
        System.out.println("[TEST] wrongPasswordReturns401: creating seed user and testing wrong password");
        String username = "auth_fail_" + System.currentTimeMillis();
        createSeedCustomer(username, "correctPass123");

        mockMvc.perform(get("/")
                .header(HttpHeaders.AUTHORIZATION, basicAuth(username, "wrongPass")))
                .andExpect(status().isUnauthorized());
        System.out.println("[PASS] wrongPasswordReturns401");
    }

    @Test
    void authenticatedGreetWithDatabaseBcryptUserSucceeds() throws Exception {
        System.out.println(
                "[TEST] authenticatedGreetWithDatabaseBcryptUserSucceeds: testing GET / with valid Basic Auth");
        String username = "auth_ok_" + System.currentTimeMillis();
        String rawPass = "pass@123";
        createSeedCustomer(username, rawPass);

        mockMvc.perform(get("/")
                .header(HttpHeaders.AUTHORIZATION, basicAuth(username, rawPass)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("hello anish")));
        System.out.println("[PASS] authenticatedGreetWithDatabaseBcryptUserSucceeds");
    }

    @Test
    void demoFileCustomerAndAdminEndpointsFlow() throws Exception {
        long ts = System.currentTimeMillis();
        String authUser = "seed_" + ts;
        String authPass = "seed@123";
        createSeedCustomer(authUser, authPass);

        String adminUser = "admin_" + ts;
        String adminPass = "admin@123";
        createSeedAdmin(adminUser, adminPass);

        String targetUser = "billGates_" + ts;
        String initialPass = "bill@123";
        String updatedPass = "billNew@123";

        // 1. POST /customer/register - create customer (public endpoint)
        String createCustomerJson = """
                {
                    "customerId": 0,
                    "username": "%s",
                    "password": "%s",
                    "balance": 0.0,
                    "serviceRequests": []
                }
                """.formatted(targetUser, initialPass);

        mockMvc.perform(post("/customer/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(createCustomerJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value(targetUser));
        System.out.println("[STEP 1 PASS] POST /customer/register");

        long customerId = findCustomerIdByUsername(targetUser);
        createdCustomerIds.add(customerId);

        // 2. GET /customer/id/{customerId}
        mockMvc.perform(get("/customer/id/{customerId}", customerId)
                .header(HttpHeaders.AUTHORIZATION, basicAuth(targetUser, initialPass)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(targetUser));
        System.out.println("[STEP 2 PASS] GET /customer/id/" + customerId);

        // 3. PUT /customer/id/{customerId}/{oldPassword}/{newPassword}
        mockMvc.perform(put("/customer/id/{customerId}/{oldPassword}/{newPassword}",
                customerId, initialPass, updatedPass)
                .header(HttpHeaders.AUTHORIZATION, basicAuth(targetUser, initialPass)))
                .andExpect(status().isNoContent());
        System.out.println("[STEP 3 PASS] PUT /customer/id/" + customerId + " (password updated)");

        // 4. PUT /customer/deposit/{customerId} (authenticating with updated password)
        String depositJson = """
                {
                    "customerId": %d,
                    "depositAmount": 500.0
                }
                """.formatted(customerId);

        mockMvc.perform(put("/customer/deposit/{customerId}", customerId)
                .header(HttpHeaders.AUTHORIZATION, basicAuth(targetUser, updatedPass))
                .contentType(MediaType.APPLICATION_JSON)
                .content(depositJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.depositAmount").value(500.0));
        System.out.println("[STEP 4 PASS] PUT /customer/deposit/" + customerId);

        // 5. PUT /customer/withdraw/{customerId}
        String withdrawJson = """
                {
                    "customerId": %d,
                    "withdrawalAmount": 100.0
                }
                """.formatted(customerId);

        mockMvc.perform(put("/customer/withdraw/{customerId}", customerId)
                .header(HttpHeaders.AUTHORIZATION, basicAuth(targetUser, updatedPass))
                .contentType(MediaType.APPLICATION_JSON)
                .content(withdrawJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.withdrawalAmount").value(100.0));
        System.out.println("[STEP 5 PASS] PUT /customer/withdraw/" + customerId);

        // 6. POST /customer/request/loan/{customerId}
        String loanJson = """
                {
                    "type": "Loan",
                    "amount": 1234.0
                }
                """;

        MvcResult loanResult = mockMvc.perform(post("/customer/request/loan/{customerId}", customerId)
                .header(HttpHeaders.AUTHORIZATION, basicAuth(targetUser, updatedPass))
                .contentType(MediaType.APPLICATION_JSON)
                .content(loanJson))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode loanNode = objectMapper.readTree(loanResult.getResponse().getContentAsString());
        long loanRequestId = loanNode.get("requestId").asLong();
        System.out
                .println("[STEP 6 PASS] POST /customer/request/loan/" + customerId + " -> requestId=" + loanRequestId);

        // 7. POST /customer/request/creditcard/{customerId}
        String cardJson = """
                {
                    "type": "CreditCard",
                    "amount": 2500.0
                }
                """;

        MvcResult cardResult = mockMvc.perform(post("/customer/request/creditcard/{customerId}", customerId)
                .header(HttpHeaders.AUTHORIZATION, basicAuth(targetUser, updatedPass))
                .contentType(MediaType.APPLICATION_JSON)
                .content(cardJson))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode cardNode = objectMapper.readTree(cardResult.getResponse().getContentAsString());
        long cardRequestId = cardNode.get("requestId").asLong();
        System.out.println(
                "[STEP 7 PASS] POST /customer/request/creditcard/" + customerId + " -> requestId=" + cardRequestId);

        // 8. Admin endpoints: approve Loan, reject CreditCard, view deposits &
        // withdrawals (must use Admin role)
        mockMvc.perform(put("/admin/approve/{customerId}/{requestType}/{requestId}",
                customerId, "Loan", loanRequestId)
                .header(HttpHeaders.AUTHORIZATION, basicAuth(adminUser, adminPass)))
                .andExpect(status().isOk());
        System.out.println("[STEP 8a PASS] PUT /admin/approve Loan");

        mockMvc.perform(put("/admin/reject/{customerId}/{requestType}/{requestId}",
                customerId, "CreditCard", cardRequestId)
                .header(HttpHeaders.AUTHORIZATION, basicAuth(adminUser, adminPass)))
                .andExpect(status().isOk());
        System.out.println("[STEP 8b PASS] PUT /admin/reject CreditCard");

        mockMvc.perform(get("/admin/customerDetails")
                .header(HttpHeaders.AUTHORIZATION, basicAuth(adminUser, adminPass)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(authUser)))
                .andExpect(content().string(containsString(targetUser)));
        System.out.println("[STEP 8c PASS] GET /admin/customerDetails");

        mockMvc.perform(get("/admin/deposits")
                .header(HttpHeaders.AUTHORIZATION, basicAuth(adminUser, adminPass)))
                .andExpect(status().isOk());
        System.out.println("[STEP 8d PASS] GET /admin/deposits");

        mockMvc.perform(get("/admin/withdrawals")
                .header(HttpHeaders.AUTHORIZATION, basicAuth(adminUser, adminPass)))
                .andExpect(status().isOk());
        System.out.println("[STEP 8e PASS] GET /admin/withdrawals");

        // 9. DELETE /customer/delete/{customerId} (as Admin or account owner)
        mockMvc.perform(delete("/customer/delete/{customerId}", customerId)
                .header(HttpHeaders.AUTHORIZATION, basicAuth(adminUser, adminPass)))
                .andExpect(status().isNoContent());
        System.out.println("[STEP 9 PASS] DELETE /customer/delete/" + customerId);

        createdCustomerIds.remove(customerId);
    }

    @Test
    void registerLoginAndAccessProtectedEndpointWithJwt() throws Exception {
        long ts = System.currentTimeMillis();
        String username = "jwt_user_" + ts;
        String password = "jwtPass@123";

        String registerJson = """
                {
                    "customerId": 0,
                    "username": "%s",
                    "password": "%s",
                    "balance": 0.0,
                    "serviceRequests": []
                }
                """.formatted(username, password);

        // 1. Register without auth
        mockMvc.perform(post("/customer/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerJson))
                .andExpect(status().isCreated());
        System.out.println("[JWT STEP 1 PASS] POST /customer/register");

        long customerId = findCustomerIdByUsername(username);
        if (customerId > 0) {
            createdCustomerIds.add(customerId);
        }

        // 2. Login without auth and receive JWT token
        String loginJson = """
                {
                    "username": "%s",
                    "password": "%s"
                }
                """.formatted(username, password);

        MvcResult loginResult = mockMvc.perform(post("/customer/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(loginJson))
                .andExpect(status().isOk())
                .andReturn();

        String jwtToken = loginResult.getResponse().getContentAsString();
        org.junit.jupiter.api.Assertions.assertFalse(jwtToken.isBlank());
        org.junit.jupiter.api.Assertions.assertNotEquals("fail", jwtToken);
        System.out.println("[JWT STEP 2 PASS] POST /customer/login -> token received");

        // 3. Access protected endpoints using Bearer JWT token
        mockMvc.perform(get("/")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtToken))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("hello anish")));
        System.out.println("[JWT STEP 3a PASS] GET / with Bearer JWT");

        mockMvc.perform(get("/customer/id/{customerId}", customerId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(username));
        System.out.println("[JWT STEP 3b PASS] GET /customer/id/" + customerId + " with Bearer JWT");
    }

    @Test
    void customerCannotAccessAdminEndpointsReturns403() throws Exception {
        long ts = System.currentTimeMillis();
        String custUser = "role_cust_" + ts;
        String custPass = "cust@123";
        createSeedCustomer(custUser, custPass);

        String adminUser = "role_admin_" + ts;
        String adminPass = "admin@123";
        createSeedAdmin(adminUser, adminPass);

        // Customer should be forbidden (403) on /admin/**
        mockMvc.perform(get("/admin/customerDetails")
                .header(HttpHeaders.AUTHORIZATION, basicAuth(custUser, custPass)))
                .andExpect(status().isForbidden());
        System.out.println("[ROLE PASS] Customer blocked from GET /admin/customerDetails with 403");

        // Admin should succeed (200)
        mockMvc.perform(get("/admin/customerDetails")
                .header(HttpHeaders.AUTHORIZATION, basicAuth(adminUser, adminPass)))
                .andExpect(status().isOk());
        System.out.println("[ROLE PASS] Admin allowed on GET /admin/customerDetails with 200");
    }

    @Test
    void customerCannotAccessAnotherCustomersAccountReturns403() throws Exception {
        long ts = System.currentTimeMillis();
        String userA = "owner_a_" + ts;
        String passA = "passA@123";
        createSeedCustomer(userA, passA);

        String userB = "owner_b_" + ts;
        String passB = "passB@123";
        long customerBId = createSeedCustomer(userB, passB);

        // Customer A trying to view, deposit into, or delete Customer B's account ->
        // 403 Forbidden
        mockMvc.perform(get("/customer/id/{customerId}", customerBId)
                .header(HttpHeaders.AUTHORIZATION, basicAuth(userA, passA)))
                .andExpect(status().isForbidden());

        String depositJson = """
                {
                    "customerId": %d,
                    "depositAmount": 100.0
                }
                """.formatted(customerBId);

        mockMvc.perform(put("/customer/deposit/{customerId}", customerBId)
                .header(HttpHeaders.AUTHORIZATION, basicAuth(userA, passA))
                .contentType(MediaType.APPLICATION_JSON)
                .content(depositJson))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/customer/delete/{customerId}", customerBId)
                .header(HttpHeaders.AUTHORIZATION, basicAuth(userA, passA)))
                .andExpect(status().isForbidden());
        System.out.println("[OWNERSHIP PASS] Customer A blocked from Customer B's account with 403");

        // Customer B accessing their own account -> 200 OK
        mockMvc.perform(get("/customer/id/{customerId}", customerBId)
                .header(HttpHeaders.AUTHORIZATION, basicAuth(userB, passB)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(userB));
        System.out.println("[OWNERSHIP PASS] Customer B allowed on own account with 200");
    }

    @Test
    void withdrawInsufficientFundsFailsAndPreservesBalance() throws Exception {
        long ts = System.currentTimeMillis();
        String user = "insuff_" + ts;
        String pass = "pass@123";
        long customerId = createSeedCustomer(user, pass);

        String depositJson = """
                {
                    "customerId": %d,
                    "depositAmount": 100.0
                }
                """.formatted(customerId);
        mockMvc.perform(put("/customer/deposit/{customerId}", customerId)
                .header(HttpHeaders.AUTHORIZATION, basicAuth(user, pass))
                .contentType(MediaType.APPLICATION_JSON)
                .content(depositJson))
                .andExpect(status().isOk());

        String withdrawJson = """
                {
                    "customerId": %d,
                    "withdrawalAmount": 250.0
                }
                """.formatted(customerId);
        mockMvc.perform(put("/customer/withdraw/{customerId}", customerId)
                .header(HttpHeaders.AUTHORIZATION, basicAuth(user, pass))
                .contentType(MediaType.APPLICATION_JSON)
                .content(withdrawJson))
                .andExpect(status().isBadRequest());

        // Balance must remain 100.0
        mockMvc.perform(get("/customer/id/{customerId}", customerId)
                .header(HttpHeaders.AUTHORIZATION, basicAuth(user, pass)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(100.0));
        System.out.println("[INSUFFICIENT FUNDS PASS] Rejected 250.0 withdraw and kept balance 100.0");
    }

    @Test
    void concurrentWithdrawalsCannotOverdraft() throws Exception {
        long ts = System.currentTimeMillis();
        String user = "race_" + ts;
        String pass = "pass@123";
        long customerId = createSeedCustomer(user, pass);

        String depositJson = """
                {
                    "customerId": %d,
                    "depositAmount": 500.0
                }
                """.formatted(customerId);
        mockMvc.perform(put("/customer/deposit/{customerId}", customerId)
                .header(HttpHeaders.AUTHORIZATION, basicAuth(user, pass))
                .contentType(MediaType.APPLICATION_JSON)
                .content(depositJson))
                .andExpect(status().isOk());

        String withdrawJson = """
                {
                    "customerId": %d,
                    "withdrawalAmount": 400.0
                }
                """.formatted(customerId);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        java.util.concurrent.Callable<Integer> withdrawTask = () -> {
            ready.countDown();
            start.await();
            return mockMvc.perform(put("/customer/withdraw/{customerId}", customerId)
                    .header(HttpHeaders.AUTHORIZATION, basicAuth(user, pass))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(withdrawJson))
                    .andReturn()
                    .getResponse()
                    .getStatus();
        };

        Future<Integer> f1 = pool.submit(withdrawTask);
        Future<Integer> f2 = pool.submit(withdrawTask);
        ready.await();
        start.countDown();

        int s1 = f1.get();
        int s2 = f2.get();
        pool.shutdown();

        // Exactly one must succeed (200) and one must fail (400)
        org.junit.jupiter.api.Assertions.assertTrue(
                (s1 == 200 && s2 == 400) || (s1 == 400 && s2 == 200),
                "Expected one 200 and one 400, got: " + s1 + " and " + s2);

        // Final balance must be 100.0 (never negative)
        mockMvc.perform(get("/customer/id/{customerId}", customerId)
                .header(HttpHeaders.AUTHORIZATION, basicAuth(user, pass)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(100.0));
        System.out.println("[CONCURRENCY PASS] Simultaneous 400.0 withdrawals -> statuses (" + s1 + ", " + s2
                + "), final balance 100.0");
    }

}
