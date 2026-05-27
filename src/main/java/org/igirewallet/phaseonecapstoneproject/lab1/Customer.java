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

    private List<Account> accounts;

    public Customer() {

        this.customerId = UUID.randomUUID().toString();
        this.accounts = new ArrayList<>();
    }

    public Customer(String fullName,
                    String email,
                    String phoneNumber) {

        this.customerId = UUID.randomUUID().toString();

        this.fullName = fullName;
        this.email = email;
        this.phoneNumber = phoneNumber;

        this.accounts = new ArrayList<>();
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

    @Override
    public String toString() {
        return "Customer{" +
                "customerId='" + customerId + '\'' +
                ", fullName='" + fullName + '\'' +
                ", email='" + email + '\'' +
                ", phoneNumber='" + phoneNumber + '\'' +
                ", totalAccounts=" + accounts.size() +
                '}';
    }
}


