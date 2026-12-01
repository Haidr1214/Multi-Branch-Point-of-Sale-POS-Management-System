-- Multi-Branch POS Management System - schema version 1
-- Matches the ERD in the Phase 1 documentation (Crow's Foot notation).

CREATE TABLE IF NOT EXISTS branch (
    branch_code VARCHAR(20)  NOT NULL PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    city        VARCHAR(60)  NOT NULL,
    address     VARCHAR(200),
    phone       VARCHAR(30),
    is_active   BOOLEAN      NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS app_user (
    username      VARCHAR(50)  NOT NULL PRIMARY KEY,
    name          VARCHAR(100) NOT NULL,
    email         VARCHAR(120) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role          ENUM('SUPER_ADMIN','BRANCH_MANAGER','DATA_ENTRY_OPERATOR','CASHIER') NOT NULL,
    branch_code   VARCHAR(20) NULL,
    salary        DECIMAL(12,2) NOT NULL DEFAULT 0,
    created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_user_branch FOREIGN KEY (branch_code) REFERENCES branch(branch_code),
    CONSTRAINT ck_user_branch CHECK ((role = 'SUPER_ADMIN' AND branch_code IS NULL)
                                  OR (role <> 'SUPER_ADMIN' AND branch_code IS NOT NULL)),
    CONSTRAINT ck_user_salary CHECK (salary >= 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS category (
    category_id INT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(60) NOT NULL UNIQUE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS product (
    product_id      VARCHAR(30)  NOT NULL PRIMARY KEY,
    name            VARCHAR(120) NOT NULL,
    category_id     INT NOT NULL,
    original_price  DECIMAL(12,2) NOT NULL,
    sale_price      DECIMAL(12,2) NOT NULL,
    price_by_unit   DECIMAL(12,2) NOT NULL DEFAULT 0,
    price_by_carton DECIMAL(12,2) NOT NULL DEFAULT 0,
    CONSTRAINT fk_product_category FOREIGN KEY (category_id) REFERENCES category(category_id),
    CONSTRAINT ck_product_prices CHECK (original_price >= 0 AND sale_price >= 0
                                        AND price_by_unit >= 0 AND price_by_carton >= 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS branch_inventory (
    branch_code         VARCHAR(20) NOT NULL,
    product_id          VARCHAR(30) NOT NULL,
    quantity            INT NOT NULL DEFAULT 0,
    low_stock_threshold INT NOT NULL DEFAULT 10,
    PRIMARY KEY (branch_code, product_id),
    CONSTRAINT fk_inv_branch  FOREIGN KEY (branch_code) REFERENCES branch(branch_code),
    CONSTRAINT fk_inv_product FOREIGN KEY (product_id)  REFERENCES product(product_id) ON DELETE CASCADE,
    CONSTRAINT ck_inv_qty CHECK (quantity >= 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS vendor (
    vendor_id    VARCHAR(30)  NOT NULL PRIMARY KEY,
    name         VARCHAR(120) NOT NULL,
    contact_info VARCHAR(200)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS vendor_product (
    vendor_id    VARCHAR(30) NOT NULL,
    product_id   VARCHAR(30) NOT NULL,
    supply_price DECIMAL(12,2) NULL,
    PRIMARY KEY (vendor_id, product_id),
    CONSTRAINT fk_vp_vendor  FOREIGN KEY (vendor_id)  REFERENCES vendor(vendor_id)  ON DELETE CASCADE,
    CONSTRAINT fk_vp_product FOREIGN KEY (product_id) REFERENCES product(product_id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS sale (
    sale_id          VARCHAR(40) NOT NULL PRIMARY KEY,
    branch_code      VARCHAR(20) NOT NULL,
    cashier_username VARCHAR(50) NOT NULL,
    sale_date        DATETIME NOT NULL,
    subtotal         DECIMAL(12,2) NOT NULL,
    discount_percent DECIMAL(5,2)  NOT NULL DEFAULT 0,
    discount_amount  DECIMAL(12,2) NOT NULL DEFAULT 0,
    tax_amount       DECIMAL(12,2) NOT NULL DEFAULT 0,
    total_amount     DECIMAL(12,2) NOT NULL,
    CONSTRAINT fk_sale_branch  FOREIGN KEY (branch_code)      REFERENCES branch(branch_code),
    CONSTRAINT fk_sale_cashier FOREIGN KEY (cashier_username) REFERENCES app_user(username),
    INDEX idx_sale_branch_date (branch_code, sale_date)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS sale_item (
    sale_id    VARCHAR(40) NOT NULL,
    product_id VARCHAR(30) NOT NULL,
    quantity   INT NOT NULL,
    unit_price DECIMAL(12,2) NOT NULL,
    PRIMARY KEY (sale_id, product_id),
    CONSTRAINT fk_si_sale    FOREIGN KEY (sale_id)    REFERENCES sale(sale_id) ON DELETE CASCADE,
    CONSTRAINT fk_si_product FOREIGN KEY (product_id) REFERENCES product(product_id),
    CONSTRAINT ck_si_qty CHECK (quantity > 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS stock_movement (
    movement_id     VARCHAR(40) NOT NULL PRIMARY KEY,
    branch_code     VARCHAR(20) NOT NULL,
    product_id      VARCHAR(30) NOT NULL,
    type            ENUM('RESTOCK','SALE','ADJUSTMENT') NOT NULL,
    quantity_change INT NOT NULL,
    performed_by    VARCHAR(50) NOT NULL,
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_sm_branch  FOREIGN KEY (branch_code)  REFERENCES branch(branch_code),
    CONSTRAINT fk_sm_product FOREIGN KEY (product_id)   REFERENCES product(product_id) ON DELETE CASCADE,
    CONSTRAINT fk_sm_user    FOREIGN KEY (performed_by) REFERENCES app_user(username),
    INDEX idx_sm_branch_time (branch_code, created_at)
) ENGINE=InnoDB;
