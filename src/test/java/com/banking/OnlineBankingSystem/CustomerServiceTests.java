package com.banking.OnlineBankingSystem;

import com.banking.OnlineBankingSystem.DAO.customerDAO;
import com.banking.OnlineBankingSystem.DAO.customerDAOJDBCImplementation;
import com.banking.OnlineBankingSystem.model.Customer;
import com.banking.OnlineBankingSystem.model.serviceRequest;
import com.banking.OnlineBankingSystem.service.customerService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.File;

@SpringBootTest
class CustomerServiceTests {

    private Long createdCustomerId;
    private customerDAO customerDAO;

    @AfterEach
    void cleanup() {
        if (createdCustomerId != null && customerDAO != null) {
            try {
                if (customerDAO.isCustomerValid(createdCustomerId)) {
                    customerDAO.deleteCustomer(createdCustomerId);
                }
            } catch (Exception ignored) {
            }
            createdCustomerId = null;
        }
        // remove any files that tests may have created so repeated test runs are clean
        new File("customerDetails.json").delete();
        new File("loanrequests.json").delete();
        new File("creditcardrequests.json").delete();
    }

    @Test
    void createLoanAndCreditCardRequestsForCustomer() {
        customerDAO = new customerDAOJDBCImplementation();
        customerService svc = new customerService(customerDAO);
       // svc.init();

        Customer c = new Customer("testUser_" + System.currentTimeMillis(), "pass");
        Customer created = svc.createCustomer(c);
        Assertions.assertNotNull(created);
        createdCustomerId = created.getCustomerId();

        serviceRequest loan = svc.createLoanRequest(created.getCustomerId(), 5000.0);
        Assertions.assertNotNull(loan);
        Assertions.assertEquals("Loan", loan.getType());

        serviceRequest card = svc.createCreditCardRequest(created.getCustomerId(), 2000.0);
        Assertions.assertNotNull(card);
        Assertions.assertEquals("CreditCard", card.getType());
    }
}
