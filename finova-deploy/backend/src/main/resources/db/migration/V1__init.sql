CREATE TABLE users (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  full_name VARCHAR(120) NOT NULL,
  email VARCHAR(150) NOT NULL,
  date_of_birth DATE NULL,
  gender VARCHAR(20) NULL,
  address VARCHAR(500) NULL,
  city VARCHAR(100) NULL,
  state VARCHAR(100) NULL,
  pin_code VARCHAR(10) NULL,
  password VARCHAR(100) NOT NULL,
  role VARCHAR(20) NOT NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  CONSTRAINT uk_users_email UNIQUE (email),
  INDEX idx_users_role (role),
  INDEX idx_users_name (full_name)
) ENGINE=InnoDB;

CREATE TABLE accounts (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  account_number VARCHAR(12) NOT NULL,
  user_id BIGINT NOT NULL,
  account_type VARCHAR(30) NOT NULL,
  balance DECIMAL(19,2) NOT NULL DEFAULT 0.00,
  status VARCHAR(20) NOT NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  CONSTRAINT uk_accounts_number UNIQUE (account_number),
  CONSTRAINT uk_accounts_user UNIQUE (user_id),
  CONSTRAINT fk_accounts_user FOREIGN KEY (user_id) REFERENCES users(id),
  CONSTRAINT chk_accounts_balance CHECK (balance >= 0),
  INDEX idx_accounts_status (status)
) ENGINE=InnoDB;

CREATE TABLE otp_verifications (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  email VARCHAR(150) NOT NULL,
  purpose VARCHAR(30) NOT NULL,
  otp_hash VARCHAR(100) NOT NULL,
  payload TEXT NULL,
  expiry_time DATETIME(6) NOT NULL,
  attempts INT NOT NULL DEFAULT 0,
  verified BOOLEAN NOT NULL DEFAULT FALSE,
  created_at DATETIME(6) NOT NULL,
  INDEX idx_otp_lookup (email, purpose, created_at)
) ENGINE=InnoDB;

CREATE TABLE transactions (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  transaction_reference VARCHAR(40) NOT NULL,
  transaction_type VARCHAR(20) NOT NULL,
  sender_account_id BIGINT NULL,
  receiver_account_id BIGINT NULL,
  amount DECIMAL(19,2) NOT NULL,
  description VARCHAR(255) NULL,
  status VARCHAR(20) NOT NULL,
  created_at DATETIME(6) NOT NULL,
  CONSTRAINT uk_tx_ref_type UNIQUE (transaction_reference, transaction_type),
  CONSTRAINT fk_tx_sender FOREIGN KEY (sender_account_id) REFERENCES accounts(id),
  CONSTRAINT fk_tx_receiver FOREIGN KEY (receiver_account_id) REFERENCES accounts(id),
  CONSTRAINT chk_tx_amount CHECK (amount > 0),
  INDEX idx_tx_sender (sender_account_id, created_at),
  INDEX idx_tx_receiver (receiver_account_id, created_at),
  INDEX idx_tx_created (created_at),
  INDEX idx_tx_type (transaction_type)
) ENGINE=InnoDB;

CREATE TABLE notifications (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  title VARCHAR(150) NOT NULL,
  message VARCHAR(500) NOT NULL,
  notification_type VARCHAR(40) NOT NULL,
  is_read BOOLEAN NOT NULL DEFAULT FALSE,
  created_at DATETIME(6) NOT NULL,
  CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES users(id),
  INDEX idx_notif_user (user_id, is_read, created_at)
) ENGINE=InnoDB;

CREATE TABLE account_applications (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  application_status VARCHAR(20) NOT NULL,
  rejection_reason VARCHAR(255) NULL,
  reviewed_by BIGINT NULL,
  reviewed_at DATETIME(6) NULL,
  created_at DATETIME(6) NOT NULL,
  CONSTRAINT fk_app_user FOREIGN KEY (user_id) REFERENCES users(id),
  CONSTRAINT fk_app_reviewer FOREIGN KEY (reviewed_by) REFERENCES users(id),
  INDEX idx_app_status (application_status)
) ENGINE=InnoDB;

CREATE TABLE audit_logs (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  performed_by BIGINT NULL,
  action VARCHAR(60) NOT NULL,
  entity_type VARCHAR(40) NOT NULL,
  entity_id VARCHAR(60) NULL,
  details TEXT NULL,
  created_at DATETIME(6) NOT NULL,
  INDEX idx_audit_actor (performed_by),
  INDEX idx_audit_created (created_at)
) ENGINE=InnoDB;

CREATE TABLE transaction_idempotency (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  idempotency_key VARCHAR(100) NOT NULL,
  transaction_reference VARCHAR(40) NOT NULL,
  created_at DATETIME(6) NOT NULL,
  CONSTRAINT uk_idem_key UNIQUE (idempotency_key)
) ENGINE=InnoDB;
