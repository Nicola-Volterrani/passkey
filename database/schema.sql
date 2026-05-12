CREATE DATABASE IF NOT EXISTS passkey;
USE passkey;

CREATE TABLE role (
  id bigint NOT NULL AUTO_INCREMENT,
  name varchar(255) NOT NULL,
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE app_user (
  id bigint NOT NULL AUTO_INCREMENT,
  username varchar(20) NOT NULL,
  firstname varchar(30) DEFAULT NULL,
  lastname varchar(30) DEFAULT NULL,
  email varchar(45) NOT NULL,
  password varchar(255) DEFAULT NULL,
  birth_date date DEFAULT NULL,
  gender varchar(1) DEFAULT NULL,
  tax_id varchar(16) DEFAULT NULL,
  last_login timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_username (username),
  UNIQUE KEY uk_email (email),
  UNIQUE KEY uk_tax_id (tax_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE user_role (
  user_id bigint NOT NULL,
  role_id bigint NOT NULL,
  PRIMARY KEY (user_id, role_id),
  CONSTRAINT fk_user_role_user FOREIGN KEY (user_id) REFERENCES app_user (id) ON DELETE CASCADE,
  CONSTRAINT fk_user_role_role FOREIGN KEY (role_id) REFERENCES role (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE webauthn_credentials (
  id bigint NOT NULL AUTO_INCREMENT,
  user_id bigint NOT NULL,
  name varchar(100) DEFAULT NULL,
  user_handle varbinary(255) NOT NULL,
  credential_id varbinary(255) DEFAULT NULL,
  public_key blob,
  signature_count bigint NOT NULL DEFAULT 0,
  attestation_object blob,
  client_data_json blob,
  created_at datetime NOT NULL,
  updated_at datetime DEFAULT NULL,
  is_passkey tinyint(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (id),
  UNIQUE KEY uk_credential_id (credential_id),
  CONSTRAINT fk_wac_user FOREIGN KEY (user_id) REFERENCES app_user (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
