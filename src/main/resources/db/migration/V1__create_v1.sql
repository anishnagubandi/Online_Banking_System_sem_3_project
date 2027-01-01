-- Initial schema migration for Online Banking System (managed by Flyway)

CREATE TABLE IF NOT EXISTS User (
    userId INT AUTO_INCREMENT,
    username VARCHAR(100) UNIQUE NOT NULL,
    password VARCHAR(100) NOT NULL,
    role VARCHAR(50) NOT NULL,
    CONSTRAINT pk_product_id PRIMARY KEY (userId)
);

CREATE TABLE IF NOT EXISTS Customer (
    userId INT,
    customerId INT AUTO_INCREMENT,
    balance DECIMAL(10,2),
    CONSTRAINT pk_customer_user_id PRIMARY KEY (customerId),
    CONSTRAINT customer_fk_user_id FOREIGN KEY (userId) REFERENCES User(userId)
);

CREATE TABLE IF NOT EXISTS Admin (
    adminId INT AUTO_INCREMENT,
    userId INT NOT NULL,
    CONSTRAINT pk_admin_id PRIMARY KEY (adminId),
    CONSTRAINT admin_fk_user_id FOREIGN KEY (userId) REFERENCES User(userId)
);

CREATE TABLE IF NOT EXISTS Deposit (
    depositId INT AUTO_INCREMENT,
    customerId INT NOT NULL,
    depositAmount DECIMAL(10,2) NOT NULL CHECK (depositAmount > 0),
    depositDate TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_deposit_id PRIMARY KEY (depositId),
    CONSTRAINT fk_deposit_customer_id FOREIGN KEY (customerId) REFERENCES Customer(customerId)
);

CREATE TABLE IF NOT EXISTS Withdraw (
    withdrawId INT AUTO_INCREMENT,
    customerId INT NOT NULL,
    withdrawalAmount DECIMAL(10,2) NOT NULL CHECK (withdrawalAmount > 0),
    withdrawalDate TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_withdraw_id PRIMARY KEY (withdrawId),
    CONSTRAINT fk_withdraw_customer_id FOREIGN KEY (customerId) REFERENCES Customer(customerId)
);

CREATE TABLE IF NOT EXISTS serviceRequest (
    requestId INT AUTO_INCREMENT,
    customerId INT NOT NULL,
    requestType VARCHAR(50) NOT NULL,
    requestAmount DECIMAL(10,2) NOT NULL CHECK (requestAmount >= 0),
    requestStatus VARCHAR(50) DEFAULT 'pending',
    requestDate TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_request_id PRIMARY KEY (requestId),
    CONSTRAINT fk_serviceRequest_customer_id FOREIGN KEY (customerId) REFERENCES Customer(customerId)
);
