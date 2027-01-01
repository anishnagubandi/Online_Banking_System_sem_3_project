package com.banking.OnlineBankingSystem.model;

import java.util.List;

/**
 * Response Data Transfer Object (a class used only to carry API response data)
 * created so that passwords (even BCrypt hashes) are not returned in JSON when
 * sending back customer details.
 */
public class CustomerResponse {
    private int userId;
    private long customerId;
    private String username;
    private String role;
    private double balance;
    private List<serviceRequest> serviceRequests;

    public CustomerResponse() {
    }

    public static CustomerResponse from(Customer customer) {
        CustomerResponse response = new CustomerResponse();
        response.setUserId(customer.getUserId());
        response.setCustomerId(customer.getCustomerId());
        response.setUsername(customer.getUsername());
        response.setRole(customer.getRole());
        response.setBalance(customer.getBalance());
        response.setServiceRequests(customer.getServiceRequests());
        return response;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(long customerId) {
        this.customerId = customerId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public double getBalance() {
        return balance;
    }

    public void setBalance(double balance) {
        this.balance = balance;
    }

    public List<serviceRequest> getServiceRequests() {
        return serviceRequests;
    }

    public void setServiceRequests(List<serviceRequest> serviceRequests) {
        this.serviceRequests = serviceRequests;
    }
}
