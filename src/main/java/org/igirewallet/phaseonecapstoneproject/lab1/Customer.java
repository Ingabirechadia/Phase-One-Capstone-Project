package org.igirewallet.phaseonecapstoneproject.lab1;


import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Customer {

    private int id;
    private String customerId;
    private String fullName;
    private String email;
    private String phoneNumber;
    private String role = "USER";
    private String accountStatus = "ACTIVE";
    private int failedAttempts = 0;
    private java.time.LocalDateTime lockedUntil;
    private java.time.LocalDateTime lastActiveAt;
    private java.time.LocalDateTime inactiveSince;

    private List<Account> accounts;

    public Customer() {

        this.customerId = UUID.randomUUID().toString();
        this.accounts = new ArrayList<>();
        this.lastActiveAt = java.time.LocalDateTime.now();
    }

    public Customer(String fullName,
                    String email,
                    String phoneNumber) {

        this.customerId = UUID.randomUUID().toString();

        this.fullName = fullName;
        this.email = email;
        this.phoneNumber = phoneNumber;

        this.accounts = new ArrayList<>();
        this.lastActiveAt = java.time.LocalDateTime.now();
    }

    public void addAccount(Account account) {
        accounts.add(account);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public List<Account> getAccounts() {
        return accounts;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getAccountStatus() {
        return accountStatus;
    }

    public void setAccountStatus(String accountStatus) {
        this.accountStatus = accountStatus;
    }

    public int getFailedAttempts() {
        return failedAttempts;
    }

    public void setFailedAttempts(int failedAttempts) {
        this.failedAttempts = failedAttempts;
    }

    public java.time.LocalDateTime getLockedUntil() {
        return lockedUntil;
    }

    public void setLockedUntil(java.time.LocalDateTime lockedUntil) {
        this.lockedUntil = lockedUntil;
    }

    public java.time.LocalDateTime getLastActiveAt() {
        return lastActiveAt;
    }

    public void setLastActiveAt(java.time.LocalDateTime lastActiveAt) {
        this.lastActiveAt = lastActiveAt;
    }

    public java.time.LocalDateTime getInactiveSince() {
        return inactiveSince;
    }

    public void setInactiveSince(java.time.LocalDateTime inactiveSince) {
        this.inactiveSince = inactiveSince;
    }

    @Override
    public String toString() {
        return "Customer{" +
                "customerId='" + customerId + '\'' +
                ", fullName='" + fullName + '\'' +
                ", email='" + email + '\'' +
                ", phoneNumber='" + phoneNumber + '\'' +
                ", accountStatus='" + accountStatus + '\'' +
                ", totalAccounts=" + accounts.size() +
                '}';
    }
}


