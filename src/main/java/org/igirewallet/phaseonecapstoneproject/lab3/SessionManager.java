package org.igirewallet.phaseonecapstoneproject.lab3;

import org.igirewallet.phaseonecapstoneproject.lab1.SavingsAccount;
import org.igirewallet.phaseonecapstoneproject.lab1.WalletAccount;

public class SessionManager {
    private static SessionManager instance;
    private String loggedInPhone;
    private WalletAccount activeWallet;
    private SavingsAccount activeSavings;
    private String customerName;

    private SessionManager() {}

    public static SessionManager getInstance() {
        if (instance == null) {
            instance = new SessionManager();
        }
        return instance;
    }

    public void login(String phone, WalletAccount wallet, SavingsAccount savings, String name) {
        this.loggedInPhone = phone;
        this.activeWallet = wallet;
        this.activeSavings = savings;
        this.customerName = name;
    }

    public void logout() {
        this.loggedInPhone = null;
        this.activeWallet = null;
        this.activeSavings = null;
        this.customerName = null;
    }

    public boolean isLoggedIn() {
        return loggedInPhone != null;
    }

    public String getLoggedInPhone() { return loggedInPhone; }
    public WalletAccount getActiveWallet() { return activeWallet; }
    public SavingsAccount getActiveSavings() { return activeSavings; }
    public String getCustomerName() { return customerName; }

    public void setActiveWallet(WalletAccount wallet) { this.activeWallet = wallet; }
    public void setActiveSavings(SavingsAccount savings) { this.activeSavings = savings; }
}