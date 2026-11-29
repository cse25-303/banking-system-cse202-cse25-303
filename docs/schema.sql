-- Database schema for the Banking System (H2). The same statements run automatically from bank.dao.Database.init().
-- Class diagram mapping:
--   User / Customer / IndividualCustomer / BusinessCustomer / Administrator  ->  users + customers + administrators
--   Account / SavingsAccount / InvestmentAccount / ChequeAccount              ->  accounts (account_type tells which)
--   Transaction                                                               ->  transactions
-- A customer owns 0..* accounts, and an account owns 0..* transactions (foreign keys with cascading delete).

CREATE TABLE IF NOT EXISTS users (
    user_id       INT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(64) NOT NULL,            -- SHA-256 hash, never the real password
    user_type     VARCHAR(12) NOT NULL             -- INDIVIDUAL, BUSINESS or ADMIN
);

CREATE TABLE IF NOT EXISTS customers (
    user_id             INT PRIMARY KEY,
    address             VARCHAR(150),
    phone               VARCHAR(20),
    first_name          VARCHAR(50),               -- individuals only
    surname             VARCHAR(50),               -- individuals only
    id_number           VARCHAR(20),               -- individuals only
    business_name       VARCHAR(100),              -- businesses only
    registration_number VARCHAR(30),               -- businesses only
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS administrators (
    user_id    INT PRIMARY KEY,
    staff_name VARCHAR(100) NOT NULL,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS accounts (
    account_number      VARCHAR(20) PRIMARY KEY,
    customer_id         INT NOT NULL,              -- an account cannot exist without a customer
    account_type        VARCHAR(30) NOT NULL,      -- SavingsAccount, InvestmentAccount or ChequeAccount
    branch              VARCHAR(50),
    balance             DECIMAL(15,2) NOT NULL,
    open_date           DATE NOT NULL,
    last_interest_month VARCHAR(7),                -- Savings and Investment only, e.g. 2026-11
    company_name        VARCHAR(100),              -- Cheque only
    company_address     VARCHAR(150),              -- Cheque only
    FOREIGN KEY (customer_id) REFERENCES customers(user_id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS transactions (
    transaction_id INT AUTO_INCREMENT PRIMARY KEY,
    account_number VARCHAR(20) NOT NULL,
    txn_type       VARCHAR(20) NOT NULL,           -- DEPOSIT, WITHDRAWAL or INTEREST
    description    VARCHAR(150),
    txn_status     VARCHAR(20) NOT NULL,
    amount         DECIMAL(15,2) NOT NULL,
    balance_after  DECIMAL(15,2) NOT NULL,
    created_at     TIMESTAMP NOT NULL,
    FOREIGN KEY (account_number) REFERENCES accounts(account_number) ON DELETE CASCADE
);
