# IgireWallet - Phase One Capstone Project

A JavaFX-based digital payment gateway prototype built with Maven, Java 21, and PostgreSQL. The application provides a secure login flow, wallet and savings account handling, transaction tracking, and user session management.

---

## Key Features

- JavaFX desktop UI with custom styling
- Secure login with 5-digit PIN
- Phone number-based authentication
- Account lockout after repeated failed PIN attempts
- Wallet and savings account data persistence
- PostgreSQL-backed database with schema migration
- Default admin promotion logic for a preconfigured admin account

---

## Technology Stack

- Java 21
- Maven
- JavaFX 21
- PostgreSQL
- ControlsFX, FormsFX, ValidatorFX, Ikonli, BootstrapFX, TilesFX, FXGL

---

## Requirements

- Java JDK 21
- Maven (bundled wrapper available)
- PostgreSQL database server
- `JAVA_HOME` configured for JDK 21

---

## Setup

1. Clone or extract the project into a local folder.
2. Install PostgreSQL and create a database:

```sql
CREATE DATABASE igirewallet;
