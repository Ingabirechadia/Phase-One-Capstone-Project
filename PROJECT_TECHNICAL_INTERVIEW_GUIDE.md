# IgireWallet Project Technical Interview Guide

## 1. Project Summary

IgireWallet is a Java 21 Maven application that simulates a mobile-money/digital-wallet system. It supports:

- Customer registration and login using a phone number and 5-digit PIN.
- Wallet deposits, withdrawals, and money transfers.
- A linked savings account for each wallet.
- Savings locks, interest, early withdrawal penalties, and loan eligibility.
- Loan requests and loan repayments.
- Transaction history, spending insights, notifications, and an admin dashboard.
- Two user interfaces:
  - A console interface in `Main.java`.
  - A JavaFX graphical interface in the `lab3` package.

The main interview idea is this:

> The console app and JavaFX app are two separate presentation layers. They do not directly call each other. They share the same business model classes from `lab1` and the same database access classes from `lab2`, so they operate on the same PostgreSQL data.

## 2. Project Structure

```text
Phase-One-Capstone-Project
├── pom.xml
├── src/main/java/module-info.java
├── src/main/java/org/igirewallet/phaseonecapstoneproject
│   ├── Main.java
│   ├── HelloController.java
│   ├── lab1
│   │   ├── Account.java
│   │   ├── WalletAccount.java
│   │   ├── SavingsAccount.java
│   │   ├── Customer.java
│   │   └── Transaction.java
│   ├── lab2
│   │   ├── DBConnection.java
│   │   ├── CustomerDAO.java
│   │   ├── AccountDAO.java
│   │   ├── TransactionDAO.java
│   │   └── ProcessedRequestDAO.java
│   └── lab3
│       ├── Launcher.java
│       ├── MainApplication.java
│       ├── WelcomeController.java
│       ├── LoginController.java
│       ├── DashboardController.java
│       ├── TransactionController.java
│       ├── NotificationController.java
│       ├── AdminController.java
│       └── SessionManager.java
└── src/main/resources
    ├── images/logo.png
    ├── styles/wallet.css
    └── org/igirewallet/phaseonecapstoneproject/hello-view.fxml
```

## 3. Maven and Dependencies

The project uses Maven through `pom.xml`.

Important configuration:

- Java version: 21.
- JavaFX version: 21.0.6.
- PostgreSQL JDBC driver: `org.postgresql:postgresql:42.7.3`.
- JavaFX Maven plugin main class:

```text
org.igirewallet.phaseonecapstoneproject/org.igirewallet.phaseonecapstoneproject.lab3.MainApplication
```

That means when the project is run through the JavaFX Maven plugin, it starts the graphical JavaFX application, not the console `Main.java`.

Main dependencies:

- `javafx-controls`: JavaFX UI controls such as `Button`, `Label`, `TableView`, `TextField`, `PasswordField`, `DatePicker`, and `PieChart`.
- `javafx-fxml`: Allows FXML usage, although the main JavaFX UI in this project is built programmatically in Java rather than through FXML.
- `java.sql`: Used for JDBC database access.
- `postgresql`: JDBC driver used to connect Java code to PostgreSQL.
- UI libraries like ControlsFX, FormsFX, ValidatorFX, BootstrapFX, TilesFX, and FXGL are declared, though the core app mostly uses standard JavaFX controls.

## 4. Java Module System

`module-info.java` defines the Java module:

```java
module org.igirewallet.phaseonecapstoneproject {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.web;
    requires java.sql;
    requires java.desktop;

    opens org.igirewallet.phaseonecapstoneproject.lab3 to javafx.fxml;
    exports org.igirewallet.phaseonecapstoneproject.lab3;
}
```

Interview explanation:

- `requires javafx.controls` allows the app to use JavaFX controls.
- `requires java.sql` allows JDBC database code.
- `requires java.desktop` is needed because `NotificationController` uses `java.awt.Toolkit.getDefaultToolkit().beep()`.
- `opens ... lab3 to javafx.fxml` allows JavaFX reflection access if FXML controllers are used.
- `exports ... lab3` exposes the JavaFX application package.

## 5. The Three Main Layers

The project is organized like this:

```text
Presentation layer:
    Console: Main.java
    JavaFX: lab3 controllers

Business/domain layer:
    lab1 classes

Database layer:
    lab2 DAO classes
```

### Presentation Layer

This is the layer the user interacts with.

Console:

- `Main.java`
- Uses `Scanner`.
- Prints menus.
- Reads user input.
- Calls DAO and domain methods directly.

JavaFX:

- `MainApplication.java`
- `WelcomeController.java`
- `LoginController.java`
- `DashboardController.java`
- `TransactionController.java`
- `NotificationController.java`
- `AdminController.java`
- `SessionManager.java`
- Uses scenes, buttons, forms, tables, charts, and event handlers.

### Business Layer

Located in `lab1`.

These classes represent the application rules:

- `Account`: abstract base class for all accounts.
- `WalletAccount`: normal wallet behavior.
- `SavingsAccount`: savings, locks, interest, and loans.
- `Customer`: customer data.
- `Transaction`: transaction data.

### Database Layer

Located in `lab2`.

These classes connect the app to PostgreSQL:

- `DBConnection`: opens database connection and creates/migrates tables.
- `CustomerDAO`: CRUD and login-related customer operations.
- `AccountDAO`: wallet/savings creation, loading, PIN validation, balance updates, loan updates.
- `TransactionDAO`: saves and reads transactions.
- `ProcessedRequestDAO`: stores processed reference IDs to prevent duplicate transaction processing.

## 6. Domain Model: `lab1`

### `Account`

`Account` is an abstract class. It defines common properties and behavior for wallet and savings accounts.

Fields:

- `accountId`
- `phoneNumber`
- `balance`
- `pin`
- `createdAt`
- `transactionHistory`

Important methods:

- `deposit(double amount)`: abstract.
- `withdraw(double amount)`: abstract.
- `processTransaction(Transaction transaction)`: abstract.
- `verifyPin(String enteredPin)`: checks if entered PIN matches the account PIN.
- `isValidPinFormat(String pin)`: checks that the PIN is exactly 5 digits.

Interview point:

> `Account` is an abstraction. It contains shared state and forces child classes to implement their own deposit and withdrawal rules.

### `WalletAccount`

`WalletAccount` extends `Account`.

Rules:

- Deposits must be greater than zero.
- Withdrawals must be greater than zero.
- Withdrawals include a fee.
- The user must have enough balance for `amount + fee`.

Withdrawal fee rules:

```text
<= 1,000 RWF       fee 50
<= 5,000 RWF       fee 100
<= 20,000 RWF      fee 300
<= 100,000 RWF     fee 500
> 100,000 RWF      fee 1,000
```

Interview point:

> Wallet withdrawal does not only subtract the requested amount. It subtracts the amount plus a calculated fee.

### `SavingsAccount`

`SavingsAccount` also extends `Account`.

It handles:

- Wallet-to-savings deposits.
- Optional 7-day savings lock.
- Early withdrawal penalty.
- Interest.
- Loan eligibility.
- Loan balance and due date.

Important constants:

```text
LOCK_PERIOD_DAYS = 7
INTEREST_RATE = 0.05
EARLY_WITHDRAWAL_PENALTY_RATE = 0.03
LOAN_TO_SAVINGS_RATIO = 0.50
MIN_SAVINGS_FOR_LOAN = 10,000
LOAN_INTEREST_RATE = 0.08
LOAN_TERM_MONTHS = 1
```

Important methods:

- `depositFromWallet(amount, lockFunds)`: increases savings and optionally starts the lock.
- `isLockMatured()`: checks if 7 days have passed.
- `calculateEarlyPenalty(amount)`: returns 3% of the amount if the lock has not matured.
- `applyInterest()`: applies 5% interest only if conditions allow.
- `requestLoan(amount)`: checks loan eligibility and adds loan plus 8% interest to loan balance.
- `repayLoan(amount)`: reduces outstanding loan balance.

Interview point:

> Savings is more complex than wallet because it has time-based behavior, penalties, interest, and loan state.

### `Customer`

Represents a registered user.

Fields include:

- `id`
- `customerId`
- `fullName`
- `email`
- `phoneNumber`
- `role`
- `failedAttempts`
- `lockedUntil`
- `accounts`

Important interview point:

> The customer has a role, so the JavaFX login can route admins to `AdminController` and normal users to `DashboardController`.

### `Transaction`

Represents money movement.

Fields:

- `transactionId`
- `referenceId`
- `amount`
- `transactionType`
- `timestamp`

Transaction types include:

- `DEPOSIT`
- `WITHDRAW`
- `TRANSFER`
- `SAVINGS_DEPOSIT`
- `SAVINGS_WITHDRAW`
- `LOAN`
- `LOAN_REPAYMENT`

Interview point:

> Every transaction has a unique reference ID, which is important for history and duplicate prevention.

## 7. Database Layer: `lab2`

### `DBConnection`

`DBConnection` connects to PostgreSQL:

```text
jdbc:postgresql://localhost:5432/igirewallet
```

It creates these tables if they do not already exist:

- `customers`
- `accounts`
- `transactions`
- `processed_requests`
- `notifications`

It also:

- Migrates an old schema if needed.
- Adds missing columns for loans, roles, failed attempts, and locks.
- Promotes a default admin phone number to role `ADMIN`.

Interview point:

> The application initializes its own schema at startup. When `DBConnection.getConnection()` is called, the app ensures the required tables and columns exist.

### `CustomerDAO`

Handles customer database operations.

Main responsibilities:

- Check if a phone number exists.
- Create/save customers.
- Find customers by id, phone, or email.
- Find all customers.
- Update customer details.
- Track failed login attempts.
- Lock account for 15 minutes after too many failed PIN attempts.
- Reset failed attempts after successful login.

### `AccountDAO`

Handles wallet and savings records in the `accounts` table.

Main responsibilities:

- Check if wallet exists.
- Validate PIN.
- Create wallet and savings accounts.
- Load wallet account.
- Load savings account.
- Update wallet/savings balance.
- Update loan balance and due date.
- Update savings lock start date.

Important design detail:

The database stores both wallet and savings in one `accounts` table using `account_type`:

```text
WALLET
SAVINGS
```

So one phone number can have two account rows:

```text
phone_number = 078...
account_type = WALLET

phone_number = 078...
account_type = SAVINGS
```

### `TransactionDAO`

Handles transaction storage and retrieval.

Main responsibilities:

- Save transactions.
- Find transactions by phone number.
- Find all transactions.
- Find transactions for admin with customer names.
- Filter transactions by date range.
- Calculate daily summary.
- Detect duplicate transfers within a delay window.

Important interview point:

> The duplicate-transfer check prevents sending the same amount from the same sender to the same recipient again within 5 minutes.

### `ProcessedRequestDAO`

Stores processed reference IDs.

Main responsibility:

- Prevent the same reference ID from being processed twice.

It checks both:

- `processed_requests`
- `transactions`

Interview point:

> This is an idempotency mechanism. It protects the system from duplicate processing if the same transaction request is repeated.

## 8. Console Application: `Main.java`

The console app is a menu-driven interface.

Startup flow:

1. Prints the IgireWallet title.
2. Calls `DBConnection.getConnection()`.
3. Loads processed reference IDs.
4. Refreshes an in-memory account cache from the database.
5. Enters a `while (true)` menu loop.

Console menu options:

```text
1. Login
2. Create Account
3. Deposit
4. Withdraw
5. Send Money
6. Savings Deposit
7. Savings Withdraw
8. View Balance
9. View Transactions
10. Request Loan
11. Repay Loan
12. Logout
13. Exit
```

State stored in `Main.java`:

- `loggedInPhone`
- `activeWallet`
- `activeSavings`
- `accountCache`
- `processedReferenceIds`
- `sessionTransactions`

Important console flow:

```text
User chooses menu option
→ Main.java reads input with Scanner
→ validates login/PIN
→ calls WalletAccount or SavingsAccount business methods
→ persists changes using DAO classes
→ records transaction using TransactionDAO
→ prints result to terminal
```

Example: console deposit

```text
deposit()
→ read amount
→ generate UUID reference
→ beginTransaction(reference)
→ activeWallet.deposit(amount)
→ persistWallet()
→ recordTransaction(reference, amount, DEPOSIT, loggedInPhone)
→ print success message
```

Example: console transfer

```text
sendMoney()
→ read recipient and amount
→ prevent sending to self
→ check recipient wallet exists
→ check duplicate transfer
→ load receiver wallet
→ debit sender wallet
→ deposit into receiver wallet
→ update both balances in database
→ save sender and receiver transactions
```

Interview point:

> The console version directly orchestrates everything in one large class. It handles input, validation, business calls, persistence, and output from `Main.java`.

## 9. JavaFX Application: `lab3`

JavaFX is the graphical user interface version of the app.

### Entry Point

The JavaFX entry point is:

```java
public class MainApplication extends Application
```

JavaFX applications extend `Application` and override:

```java
public void start(Stage primaryStage)
```

In this project:

```text
MainApplication.start()
→ stores primaryStage
→ sets title and minimum size
→ calls showWelcomeScreen()
→ primaryStage.show()
```

### Stage and Scene

Important JavaFX concepts:

- `Stage`: the main application window.
- `Scene`: the content currently displayed inside the stage.
- `Node`: any UI element, such as `Button`, `Label`, `VBox`, `BorderPane`, or `TableView`.
- `Layout panes`: containers that arrange UI elements, such as `VBox`, `HBox`, `GridPane`, and `BorderPane`.

In this project:

```text
primaryStage = main window
Scene = current screen
Controller.getView() = root JavaFX layout for that screen
```

Example from `MainApplication`:

```java
LoginController loginController = new LoginController();
loginController.setMainApp(this);

Scene scene = new Scene(loginController.getView(), 900, 600);
scene.getStylesheets().add(getClass().getResource("/styles/wallet.css").toExternalForm());

primaryStage.setScene(scene);
```

Interview explanation:

> Each screen is built by a controller. The controller returns a root layout using `getView()`. `MainApplication` wraps that layout in a `Scene` and places it on the primary stage.

### Programmatic UI Instead of FXML

Although the project includes JavaFX FXML dependencies and a default `hello-view.fxml`, the main wallet UI is built programmatically.

That means the code creates UI elements directly:

```java
Button loginBtn = new Button("Login");
TextField phoneField = new TextField();
VBox card = new VBox(20);
```

Instead of defining screens in `.fxml` files.

Interview point:

> The main JavaFX UI is not FXML-driven. It uses Java controller classes that construct layouts and controls directly in code.

## 10. Main JavaFX Controllers

### `Launcher`

`Launcher` simply calls:

```java
MainApplication.main(args);
```

This is sometimes used because some IDEs handle JavaFX startup better through a normal main class.

### `MainApplication`

Main JavaFX application class.

Responsibilities:

- Owns the main `Stage`.
- Shows welcome screen.
- Shows login screen.
- Sets scene CSS.
- Provides `getPrimaryStage()` so controllers can switch scenes.

Important methods:

- `start(Stage primaryStage)`
- `showWelcomeScreen()`
- `showLoginScreen()`
- `showMainApp()`
- `getPrimaryStage()`

### `WelcomeController`

Builds the first screen.

Features:

- Shows logo from `/images/logo.png`.
- Shows title and subtitle.
- Has a `Get Started` button.
- Uses `FadeTransition` animation.

Flow:

```text
User clicks Get Started
→ mainApp.showLoginScreen()
```

### `LoginController`

Handles login and account creation.

Login responsibilities:

- Build phone/PIN form.
- Build numeric PIN pad.
- Validate phone and PIN.
- Check account exists.
- Check lock status.
- Validate PIN using `AccountDAO`.
- Track failed attempts through `CustomerDAO`.
- Load wallet and savings accounts.
- Store login state in `SessionManager`.
- Route admin users to `AdminController`.
- Route normal users to `DashboardController`.

Login flow:

```text
User enters phone and PIN
→ attemptLogin()
→ customerDAO.findByPhone(phone)
→ check lockedUntil
→ accountDAO.walletExists(phone)
→ accountDAO.validatePin(phone, pin, WALLET)
→ customerDAO.resetFailedAttempts(phone)
→ accountDAO.loadWallet(phone)
→ accountDAO.loadSavings(phone)
→ SessionManager.login(phone, wallet, savings, customerName)
→ openDashboard() or openAdminDashboard()
```

Account creation flow:

```text
User clicks Create Account
→ showCreateAccountForm()
→ validate name, phone, PIN, confirm PIN
→ check duplicate phone
→ customerDAO.save(customer)
→ accountDAO.insertAccount(phone, WALLET, pin, 0)
→ accountDAO.insertAccount(phone, SAVINGS, pin, 0)
```

Interview point:

> JavaFX login is event-driven. Nothing happens until the user clicks a button, and button handlers call the DAO layer.

### `SessionManager`

Stores current logged-in user state for the JavaFX app.

It is a singleton:

```java
SessionManager.getInstance()
```

Stored data:

- `loggedInPhone`
- `activeWallet`
- `activeSavings`
- `customerName`

Why it exists:

JavaFX has many controllers. After login, the app needs a central place where all controllers can access the current user.

Interview point:

> `SessionManager` replaces the static login fields used by the console app. The console stores state in `Main.java`; JavaFX stores state in `SessionManager`.

### `DashboardController`

Builds the main user dashboard.

Features:

- Sidebar navigation.
- Header with customer name.
- Dark/light mode toggle.
- Notification bell.
- Wallet and savings balance cards.
- Deposit form.
- Withdraw form.
- Send money form.
- Savings deposit/withdraw UI.
- Loan request/repayment UI.
- Transaction history table.
- Search and date filters.
- Spending insights pie chart.

Important flow:

```text
Button click in dashboard
→ calls a show... method
→ builds a new VBox form/table/chart
→ updateMainContent(content)
```

For financial actions:

```text
Dashboard form
→ calls TransactionController.process...
→ refreshSessionAccounts()
→ reloads active wallet and savings from database
→ updates screen
```

Example deposit flow in JavaFX:

```text
User enters amount and PIN
→ clicks Confirm Deposit
→ DashboardController.showDeposit() button handler runs
→ transactionController.processDeposit(amount, phone, pin)
→ TransactionController validates PIN
→ loads wallet from database
→ wallet.deposit(amount)
→ accountDAO.updateBalance(...)
→ transactionDAO.save(...)
→ processedRequestDAO.save(...)
→ notificationController.createTransactionNotification(...)
→ DashboardController.refreshSessionAccounts()
```

### `TransactionController`

This is the JavaFX transaction service/controller.

It contains the business orchestration for JavaFX actions:

- `processDeposit`
- `processWithdraw`
- `processSendMoney`
- `processSavingsDeposit`
- `processSavingsWithdraw`
- `processLoanRequest`
- `processLoanRepayment`
- `getTransactionHistory`
- `getTransactionHistoryByDateRange`
- `getDailySummary`
- `exportToCSV`

It uses:

- `AccountDAO`
- `TransactionDAO`
- `CustomerDAO`
- `ProcessedRequestDAO`
- `NotificationController`

Important interview point:

> In the JavaFX version, `DashboardController` is mostly UI, while `TransactionController` performs transaction processing. This is cleaner than putting every operation directly into the dashboard UI code.

Database transaction handling:

For operations that update multiple records, `TransactionController` uses JDBC transactions:

```text
conn.setAutoCommit(false)
→ perform multiple updates/inserts
→ conn.commit()
→ if error: conn.rollback()
```

This matters for transfers:

```text
sender balance update
receiver balance update
sender transaction insert
receiver transaction insert
processed request insert
```

These must succeed or fail together.

Interview point:

> Money transfer uses a database transaction to maintain consistency. If one update fails, the whole operation rolls back.

### `NotificationController`

Handles user notifications.

Responsibilities:

- Create notification bell.
- Show toast popups.
- Save notifications to database.
- Load unread notification count.
- Open notification drawer.
- Mark notifications as read.
- Clear notifications.
- Play a simple system beep.

The notifications are stored in the `notifications` table.

Interview point:

> Notifications are not just temporary UI messages. They are saved in the database and linked to customers.

### `AdminController`

Admin dashboard for users whose role is `ADMIN`.

Features:

- Total registered users.
- Total transaction count.
- Total transaction volume.
- Loan volume.
- Global transaction table.
- Search by customer, phone, type, or reference.
- Registered users table.
- User lock status display.

Admin routing happens in `LoginController`:

```text
if role == ADMIN
→ openAdminDashboard()
else
→ openDashboard()
```

## 11. How JavaFX Is Connected to the Console

This is the most important interview section.

The JavaFX app is not connected to the console by directly calling `Main.java`.

Instead, both interfaces connect through shared lower layers:

```text
             ┌────────────────────┐
             │ Console: Main.java │
             └─────────┬──────────┘
                       │
                       │ uses
                       ▼
        ┌─────────────────────────────┐
        │ lab1 business/domain models │
        └──────────────┬──────────────┘
                       │
                       │ persisted by
                       ▼
        ┌─────────────────────────────┐
        │ lab2 DAO/database layer     │
        └──────────────┬──────────────┘
                       ▲
                       │ uses
             ┌─────────┴──────────────┐
             │ JavaFX: lab3 UI         │
             └────────────────────────┘
```

Another way to say it:

```text
Console UI and JavaFX UI are siblings.
They share the same models and database.
JavaFX does not sit on top of the console.
The console does not sit on top of JavaFX.
```

### Shared Classes

Both console and JavaFX use:

- `WalletAccount`
- `SavingsAccount`
- `Customer`
- `Transaction`
- `CustomerDAO`
- `AccountDAO`
- `TransactionDAO`
- `ProcessedRequestDAO`
- `DBConnection`

### Separate State Management

Console state:

```java
private static String loggedInPhone;
private static WalletAccount activeWallet;
private static SavingsAccount activeSavings;
```

JavaFX state:

```java
SessionManager.getInstance().login(phone, wallet, savings, customerName);
```

Interview answer:

> The console stores the active user in static fields inside `Main.java`. The JavaFX app stores active user state in a singleton called `SessionManager`, because multiple JavaFX controllers need access to the logged-in user.

### Separate Input Systems

Console:

```text
Scanner reads text from terminal.
Methods print messages with System.out.println().
```

JavaFX:

```text
TextField, PasswordField, Button, TableView, and other controls collect/display data.
Button click handlers trigger methods.
```

Interview answer:

> The console is blocking and menu-driven. JavaFX is event-driven. In the console, the program waits for text input inside a loop. In JavaFX, the application waits for UI events like button clicks.

### Shared Database

If a user creates an account in the console, the JavaFX app can load it because both use PostgreSQL.

If a user deposits money in JavaFX, the console app can show the new balance because both use `AccountDAO` and the same `accounts` table.

That is the real connection.

## 12. Console vs JavaFX: Same Feature Example

### Deposit in Console

```text
Main.deposit()
→ activeWallet.deposit(amount)
→ accountDAO.updateBalance(...)
→ transactionDAO.save(...)
→ processedRequestDAO.save(...)
→ System.out.println(...)
```

### Deposit in JavaFX

```text
DashboardController.showDeposit()
→ user clicks Confirm Deposit
→ TransactionController.processDeposit(...)
→ wallet.deposit(amount)
→ accountDAO.updateBalance(...)
→ transactionDAO.save(...)
→ processedRequestDAO.save(...)
→ notificationController.createTransactionNotification(...)
→ refreshSessionAccounts()
```

Same core idea:

- Validate amount and PIN.
- Update wallet balance.
- Save transaction.
- Save processed reference.

Different presentation:

- Console prints output.
- JavaFX updates UI and shows notifications.

## 13. Important JavaFX Concepts Used

### Event Handling

Buttons use `setOnAction`.

Example:

```java
loginBtn.setOnAction(e -> attemptLogin());
```

Meaning:

> When the user clicks the login button, JavaFX calls `attemptLogin()`.

### Layouts

The project uses:

- `BorderPane`: divides screen into top, left, center, right, bottom.
- `VBox`: vertical layout.
- `HBox`: horizontal layout.
- `GridPane`: grid layout, used for the PIN pad and admin stats.
- `ScrollPane`: scrollable content.

### Tables

`TableView` is used for transaction history and admin logs.

Each `TableColumn` defines how to display a value from an object.

Example:

```text
Transaction object
→ Date column
→ Type column
→ Amount column
→ Reference column
```

### Charts

`PieChart` is used for spending insights.

The app groups transactions by type and creates chart data from totals.

### Styling

The project uses:

- External CSS: `src/main/resources/styles/wallet.css`
- Inline styles in controllers.
- Theme methods in `DashboardController` for dark and light mode.

CSS is loaded into scenes with:

```java
scene.getStylesheets().add(
    getClass().getResource("/styles/wallet.css").toExternalForm()
);
```

### Resources

Resources are loaded from `src/main/resources`.

Example:

```java
getClass().getResourceAsStream("/images/logo.png")
```

This loads the logo for the welcome screen.

## 14. Database Tables

### `customers`

Stores user identity and login/admin status.

Columns:

- `id`
- `full_name`
- `email`
- `phone_number`
- `role`
- `failed_attempts`
- `locked_until`

### `accounts`

Stores both wallet and savings accounts.

Columns:

- `id`
- `phone_number`
- `account_type`
- `balance`
- `pin`
- `lock_start`
- `loan_balance`
- `loan_due_date`

Important constraint:

```text
UNIQUE (phone_number, account_type)
```

This allows one wallet and one savings account per phone number.

### `transactions`

Stores money movement.

Columns:

- `id`
- `phone_number`
- `reference_id`
- `amount`
- `transaction_type`
- `timestamp`

Important constraint:

```text
reference_id UNIQUE
```

### `processed_requests`

Stores transaction reference IDs that have already been processed.

Used for duplicate prevention.

### `notifications`

Stores JavaFX user notifications.

Columns:

- `id`
- `customer_id`
- `message`
- `type`
- `reference_id`
- `amount`
- `is_read`
- `created_at`

## 15. Important User Flows

### Registration

```text
User enters name, email, phone, PIN
→ validate PIN is 5 digits
→ check phone is not already registered
→ save customer
→ create WALLET account
→ create SAVINGS account
```

### Login

```text
User enters phone and PIN
→ find customer
→ check account lock
→ validate wallet exists
→ validate PIN
→ reset failed attempts
→ load wallet and savings
→ save session
→ route user/admin
```

### Failed Login Lock

```text
Wrong PIN
→ increment failed attempts
→ if attempts >= 3
→ lock account for 15 minutes
```

### Transfer

```text
Sender enters recipient, amount, PIN
→ prevent self-transfer
→ verify recipient exists
→ verify PIN
→ check duplicate recent transfer
→ check sender balance
→ subtract sender balance
→ add receiver balance
→ save sender transaction
→ save receiver transaction
→ save processed reference
→ create notifications
```

### Savings Deposit

```text
User enters amount, PIN, lock option
→ verify PIN
→ verify wallet balance
→ subtract wallet
→ add savings
→ optionally set lock_start
→ save transaction
```

### Savings Withdrawal

```text
User enters amount and PIN
→ verify PIN
→ calculate penalty if lock is active
→ subtract amount + penalty from savings
→ add amount to wallet
→ save transaction
```

### Loan Request

```text
User enters loan amount and PIN
→ verify PIN
→ calculate available loan
→ reject if unavailable or too high
→ add approved amount to wallet
→ add amount + 8% interest to loan balance
→ set due date if needed
→ save transaction
```

### Loan Repayment

```text
User enters repayment amount and PIN
→ verify PIN
→ check outstanding loan
→ check wallet balance
→ subtract repayment from wallet
→ reduce loan balance
→ clear due date if fully paid
→ save transaction
```

## 16. Security and Validation

Implemented:

- 5-digit PIN validation.
- PIN verification before financial operations.
- Account lock after repeated failed login attempts in JavaFX.
- Duplicate transaction reference checks.
- Duplicate transfer prevention within 5 minutes.
- Database unique constraints on phone/account type and transaction reference ID.
- Prepared statements to reduce SQL injection risk.

Limitations you should be honest about in an interview:

- PINs are stored as plain text in the database. A production system should hash PINs.
- Database credentials are hard-coded. A production system should use environment variables or a secure secret manager.
- Some business logic is duplicated between console `Main.java` and JavaFX `TransactionController`.
- There are no visible automated tests in the current project structure.
- The JavaFX UI is mostly programmatic and contains many inline styles, which could be refactored into CSS for maintainability.

## 17. Object-Oriented Programming Concepts

### Inheritance

`WalletAccount` and `SavingsAccount` inherit from `Account`.

### Abstraction

`Account` is abstract and defines common account behavior while forcing subclasses to implement account-specific operations.

### Encapsulation

Fields are private/protected and accessed through getters/setters and methods.

### Polymorphism

Both wallet and savings accounts can be treated as `Account`, but their `withdraw` and `deposit` methods behave differently.

Example:

```text
WalletAccount.withdraw()
→ includes wallet withdrawal fee

SavingsAccount.withdraw()
→ includes early lock penalty if applicable
```

## 18. Technical Interview Answers

### What is this project?

It is a Java 21 digital wallet application using JavaFX for the graphical UI, JDBC/PostgreSQL for persistence, and object-oriented domain classes for wallet, savings, transaction, customer, and loan behavior.

### What is JavaFX doing in the project?

JavaFX provides the graphical user interface. It creates windows, screens, buttons, forms, tables, notifications, and charts. Users interact with JavaFX controls instead of typing menu choices into the console.

### How is JavaFX connected to the console?

JavaFX is not directly connected to the console. Both are separate front ends. They share the same domain classes in `lab1` and the same DAO/database classes in `lab2`. The real connection is the shared business model and PostgreSQL database.

### Why do you have both `Main.java` and `MainApplication.java`?

`Main.java` is the console version. It uses `Scanner` and terminal output. `MainApplication.java` is the JavaFX version. It extends `Application` and uses `Stage`, `Scene`, and controllers to display a graphical interface.

### What is the role of `TransactionController`?

It processes JavaFX financial operations. It validates PINs, loads accounts, updates balances, saves transactions, prevents duplicates, manages JDBC transactions, and creates notifications.

### What is the role of `SessionManager`?

It stores the currently logged-in JavaFX user. Since many JavaFX controllers need the active phone number, wallet, savings account, and customer name, `SessionManager` provides a shared singleton session.

### What happens when a user logs in?

The app finds the customer by phone number, checks if the account is locked, verifies the wallet exists, validates the PIN, resets failed attempts, loads wallet and savings accounts, stores them in `SessionManager`, then opens either the normal dashboard or admin dashboard depending on the customer role.

### What happens during a transfer?

The app validates sender and recipient, prevents sending to self, checks PIN, checks recent duplicate transfers, verifies the sender has enough balance, subtracts from sender, adds to receiver, saves two transactions, saves the processed reference ID, and creates notifications. In JavaFX this is done inside a JDBC transaction so all database updates succeed or fail together.

### Why use DAOs?

DAO means Data Access Object. DAOs separate SQL/database code from UI and domain logic. Instead of writing SQL inside every screen, controllers call methods like `accountDAO.loadWallet(phone)` or `transactionDAO.findByPhone(phone)`.

### Why use PostgreSQL?

PostgreSQL stores persistent customer, account, transaction, processed request, and notification data. This allows both the console and JavaFX versions to see the same data even after the app restarts.

### What would you improve?

I would hash PINs, move database credentials into environment variables, reduce duplicated logic between console and JavaFX, add automated tests, move more inline JavaFX styles into CSS, and possibly introduce a service layer shared by both console and JavaFX.

## 19. Strong Interview Explanation of Architecture

Use this if they ask you to explain the whole system:

> IgireWallet has a layered architecture. The bottom layer is PostgreSQL, accessed through DAO classes in `lab2`. The middle layer is the business/domain model in `lab1`, with classes like `WalletAccount`, `SavingsAccount`, `Customer`, and `Transaction`. The top layer has two user interfaces: a console interface in `Main.java` and a JavaFX interface in `lab3`. The console uses `Scanner` and menu choices, while JavaFX uses stages, scenes, controllers, forms, buttons, and tables. They are connected by using the same domain classes and DAO classes, not by directly calling each other.

## 20. Run Commands

Run JavaFX app with Maven:

```powershell
.\mvnw.cmd javafx:run
```

Compile/package:

```powershell
.\mvnw.cmd clean package
```

The JavaFX Maven plugin is configured to start:

```text
org.igirewallet.phaseonecapstoneproject.lab3.MainApplication
```

## 21. Quick Mental Model

Remember this simple version:

```text
lab1 = what the app is about
      accounts, customers, savings, loans, transactions

lab2 = how the app saves data
      PostgreSQL connection and DAO classes

lab3 = how the JavaFX user interacts
      screens, buttons, tables, notifications, dashboard

Main.java = console version
      menu, Scanner, System.out.println
```

And the most important sentence:

> JavaFX and the console are two separate interfaces connected through the same business logic and database layer.
