package com.banking.OnlineBankingSystem.controller;

import com.banking.OnlineBankingSystem.DAO.userDAO;
import com.banking.OnlineBankingSystem.model.Customer;
import com.banking.OnlineBankingSystem.model.CustomerResponse;
import com.banking.OnlineBankingSystem.model.Deposit;
import com.banking.OnlineBankingSystem.model.PasswordUpdateRequest;
import com.banking.OnlineBankingSystem.model.UserPrincipal;
import com.banking.OnlineBankingSystem.model.Withdraw;
import com.banking.OnlineBankingSystem.model.serviceRequest;
import com.banking.OnlineBankingSystem.service.customerService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/customer")
public class customerController {

    private final customerService customerService; //to use the customerService class.
    private final userDAO userDAO;

    public customerController(customerService customerService, userDAO userDAO){
        this.customerService=customerService;
        this.userDAO=userDAO;
    }

    // Allows access if the authenticated user is an Admin or owns the requested customerId.
    private boolean canCurrentUserAccessCustomer(long customerId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserPrincipal principal)) {
            return false;
        }
        if ("Admin".equals(principal.getRole())) {
            return true;
        }
        return userDAO.doesUserOwnCustomer(principal.getUserId(), customerId);
    }

    //CREATING A CUSTOMER.
    @PostMapping("/register")
    public ResponseEntity<CustomerResponse> createCustomer(@RequestBody Customer customer){
        if(customer == null || customer.getUsername() == null || customer.getUsername().isBlank()
                || customer.getPassword() == null || customer.getPassword().isBlank()){
            throw new IllegalArgumentException("Username and password are required.");
        }
        Customer createdCustomer=customerService.createCustomer(customer);
        if(createdCustomer==null){
            throw new IllegalArgumentException("Could not register customer.");
        }
        return new ResponseEntity<>(CustomerResponse.from(createdCustomer), HttpStatus.CREATED);
    }

    //method to LOG IN
    @PostMapping("/login")
    public ResponseEntity<String> login(@RequestBody Customer customer){
        if(customer == null || customer.getUsername() == null || customer.getUsername().isBlank()
                || customer.getPassword() == null || customer.getPassword().isBlank()){
            throw new IllegalArgumentException("Username and password are required.");
        }
        return ResponseEntity.ok(customerService.verifyLogin(customer));
    }
    //DELETE METHODS.

    //DELETING A CUSTOMER ALONG WITH CUSTOMER HISTORY.
    @DeleteMapping("/delete/{customerId}")
    public ResponseEntity<Void> deleteCustomer(@PathVariable long customerId){
        if(!canCurrentUserAccessCustomer(customerId)){
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        boolean deleted=customerService.deleteCustomer(customerId);

        //now check if deletion is successful.
        if(!deleted){
            return ResponseEntity.notFound().build(); //we get a (error 404).
        }
        return ResponseEntity.noContent().build(); // (204 no content) is returned on success.
    }


    //LOAD RELATED METHODS.
    //we get all the students.
    //I COMMENTED THIS METHOD AS IT IS NOT A FEASIBLE ONE.
    /*
    @GetMapping("/customerDetails")
    public ResponseEntity<List<Customer>> getAllCustomers(){
        return ResponseEntity.ok(customerService.getAllCustomers());// all data is retrieved and a (200 ok) is given.
    }
    */
    //getting a customer using a customerId.
    @GetMapping("/id/{customerId}")
    public ResponseEntity<CustomerResponse> getCustomerById(@PathVariable long customerId){
        if(!canCurrentUserAccessCustomer(customerId)){
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        Customer customer=customerService.getCustomerById(customerId);
        if(customer==null){
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(CustomerResponse.from(customer));
    }

    //UPDATE related methods.
    //we use this method in case of an update in customer details.
    //FEELS REDUNDANT.WILL INCLUDE IT IF IT IS NECESSARY LATER.
    /*
    @PutMapping("/id/{customerId}")
    public ResponseEntity<Customer> updateCustomerBalance(@PathVariable long customerId,@RequestBody Customer customer){
        Customer updatedCustomer=customerService.updateCustomer(customerId,customer);
        if(updatedCustomer==null){
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(updatedCustomer);
    }

     */
    //UPDATING A CUSTOMER'S PASSWORD (credentials sent in JSON body, not URL path).
    @PutMapping("/id/{customerId}/password")
    public ResponseEntity<Void> updateCustomerPassword(@PathVariable long customerId, @RequestBody PasswordUpdateRequest request){
        if(!canCurrentUserAccessCustomer(customerId)){
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        if(request == null || request.getOldPassword() == null || request.getNewPassword() == null || request.getNewPassword().isBlank()){
            return ResponseEntity.badRequest().build();
        }
        boolean success=customerService.updateCustomerPassword(customerId, request.getOldPassword(), request.getNewPassword());
        if(!success){
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.noContent().build(); // (204 no content) is returned on success.
    }

    //we use this when a customer wants to deposit money into his account based on customerId.
    @PutMapping("/deposit/{customerId}")
    public ResponseEntity<Deposit> DepositByCustomer(@PathVariable long customerId,@RequestBody Deposit newDeposit) throws IOException {
        if(!canCurrentUserAccessCustomer(customerId)){
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        if(newDeposit == null || newDeposit.getDepositAmount() <= 0){
            throw new IllegalArgumentException("Deposit amount must be greater than 0.");
        }
        Customer requiredCustomer=customerService.getCustomerById(customerId); //we get the required customer based on id.
        if(requiredCustomer==null){
            return ResponseEntity.notFound().build();
        }
        Deposit customerDeposit=customerService.depositMoney(requiredCustomer,newDeposit.getDepositAmount());//now we deposit money in user's account.
        if(customerDeposit==null){
            throw new IllegalArgumentException("Deposit could not be completed.");
        }
        return ResponseEntity.ok(customerDeposit);
    }

    //we use this when a customer wants to withdraw money from his account based on customerId.
    @PutMapping("/withdraw/{customerId}")
    public ResponseEntity<Withdraw> WithdrawalByCustomer(@PathVariable long customerId, @RequestBody Withdraw newWithdrawal) throws IOException {
        if(!canCurrentUserAccessCustomer(customerId)){
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        if(newWithdrawal == null || newWithdrawal.getWithdrawalAmount() <= 0){
            throw new IllegalArgumentException("Withdrawal amount must be greater than 0.");
        }
        Customer requiredCustomer=customerService.getCustomerById(customerId); //we get the required customer based on id.
        if(requiredCustomer==null){
            return ResponseEntity.notFound().build();
        }
        Withdraw customerWithdrawal=customerService.withdrawMoney(requiredCustomer,newWithdrawal.getWithdrawalAmount());//now we withdraw money from user's account.
        if(customerWithdrawal==null){
            throw new IllegalArgumentException("Insufficient balance or invalid withdrawal.");
        }
        return ResponseEntity.ok(customerWithdrawal);
    }

    //customer uses this method to create a loan request
    @PostMapping("/request/loan/{customerId}")
    public ResponseEntity<serviceRequest> createLoanRequest(@PathVariable long customerId, @RequestBody serviceRequest request) {
        if(!canCurrentUserAccessCustomer(customerId)){
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        if(request == null || request.getAmount() <= 0){
            throw new IllegalArgumentException("Loan amount must be greater than 0.");
        }
        serviceRequest created = customerService.createLoanRequest(customerId, request.getAmount());
        if (created == null) {
            return ResponseEntity.notFound().build();
        }
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    //customer uses this method to create a credit card request
    @PostMapping("/request/creditcard/{customerId}")
    public ResponseEntity<serviceRequest> createCreditCardRequest(@PathVariable long customerId, @RequestBody serviceRequest request) {
        if(!canCurrentUserAccessCustomer(customerId)){
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        if(request == null || request.getAmount() <= 0){
            throw new IllegalArgumentException("Credit card request amount must be greater than 0.");
        }
        serviceRequest created = customerService.createCreditCardRequest(customerId, request.getAmount());
        if (created == null) {
            return ResponseEntity.notFound().build();
        }
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }
}
