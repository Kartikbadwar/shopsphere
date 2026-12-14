-- V1: initial schema (matches the JPA entities)

CREATE TABLE users (
    id          BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(255) NOT NULL,
    email       VARCHAR(255) NOT NULL,
    password    VARCHAR(255) NOT NULL,
    role        VARCHAR(255) NOT NULL,
    enabled     BIT(1) NOT NULL DEFAULT b'1',
    created_at  DATETIME(6) NOT NULL,
    CONSTRAINT uk_users_email UNIQUE (email)
);

CREATE TABLE categories (
    id    BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name  VARCHAR(255) NOT NULL,
    CONSTRAINT uk_categories_name UNIQUE (name)
);

CREATE TABLE products (
    id           BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name         VARCHAR(200) NOT NULL,
    description  VARCHAR(2000),
    image_url    VARCHAR(1000),
    price        DECIMAL(12,2) NOT NULL,
    stock        INT NOT NULL,
    active       BIT(1) NOT NULL DEFAULT b'1',
    category_id  BIGINT NOT NULL,
    seller_id    BIGINT NOT NULL,
    created_at   DATETIME(6) NOT NULL,
    CONSTRAINT fk_products_category FOREIGN KEY (category_id) REFERENCES categories (id),
    CONSTRAINT fk_products_seller   FOREIGN KEY (seller_id)   REFERENCES users (id)
);
CREATE INDEX idx_product_name     ON products (name);
CREATE INDEX idx_product_category ON products (category_id);
CREATE INDEX idx_product_price    ON products (price);

CREATE TABLE carts (
    id       BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id  BIGINT NOT NULL,
    CONSTRAINT fk_carts_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT uk_carts_user_id UNIQUE (user_id)
);

CREATE TABLE cart_items (
    id          BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    cart_id     BIGINT NOT NULL,
    product_id  BIGINT NOT NULL,
    quantity    INT NOT NULL,
    CONSTRAINT fk_cart_items_cart    FOREIGN KEY (cart_id)    REFERENCES carts (id),
    CONSTRAINT fk_cart_items_product FOREIGN KEY (product_id) REFERENCES products (id),
    CONSTRAINT uk_cart_items_cart_product UNIQUE (cart_id, product_id)
);

CREATE TABLE wishlist_items (
    id          BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT NOT NULL,
    product_id  BIGINT NOT NULL,
    created_at  DATETIME(6) NOT NULL,
    CONSTRAINT fk_wishlist_user    FOREIGN KEY (user_id)    REFERENCES users (id),
    CONSTRAINT fk_wishlist_product FOREIGN KEY (product_id) REFERENCES products (id),
    CONSTRAINT uk_wishlist_user_product UNIQUE (user_id, product_id)
);

CREATE TABLE reviews (
    id           BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    product_id   BIGINT NOT NULL,
    user_id      BIGINT NOT NULL,
    rating       INT NOT NULL,
    review_text  VARCHAR(1000),
    created_at   DATETIME(6) NOT NULL,
    CONSTRAINT fk_reviews_product FOREIGN KEY (product_id) REFERENCES products (id),
    CONSTRAINT fk_reviews_user    FOREIGN KEY (user_id)    REFERENCES users (id),
    CONSTRAINT uk_reviews_product_user UNIQUE (product_id, user_id)
);

CREATE TABLE coupons (
    id                BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    code              VARCHAR(30) NOT NULL,
    discount_type     VARCHAR(255) NOT NULL,
    discount_value    DECIMAL(12,2) NOT NULL,
    min_order_amount  DECIMAL(12,2) NOT NULL DEFAULT 0,
    max_discount      DECIMAL(12,2),
    usage_limit       INT,
    used_count        INT NOT NULL DEFAULT 0,
    expires_at        DATETIME(6) NULL,
    active            BIT(1) NOT NULL DEFAULT b'1',
    created_at        DATETIME(6) NOT NULL,
    CONSTRAINT uk_coupons_code UNIQUE (code)
);

CREATE TABLE orders (
    id                BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id           BIGINT NOT NULL,
    status            VARCHAR(255) NOT NULL,
    total_amount      DECIMAL(14,2) NOT NULL,
    created_at        DATETIME(6) NOT NULL,
    payment_deadline  DATETIME(6) NOT NULL,
    shipping_name     VARCHAR(100),
    shipping_phone    VARCHAR(20),
    shipping_address  VARCHAR(300),
    shipping_city     VARCHAR(100),
    shipping_state    VARCHAR(100),
    shipping_pincode  VARCHAR(10),
    coupon_code       VARCHAR(30),
    discount_amount   DECIMAL(14,2),
    CONSTRAINT fk_orders_user FOREIGN KEY (user_id) REFERENCES users (id)
);
CREATE INDEX idx_order_user            ON orders (user_id);
CREATE INDEX idx_order_status_deadline ON orders (status, payment_deadline);

CREATE TABLE order_items (
    id            BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    order_id      BIGINT NOT NULL,
    product_id    BIGINT NOT NULL,
    product_name  VARCHAR(255) NOT NULL,
    unit_price    DECIMAL(12,2) NOT NULL,
    quantity      INT NOT NULL,
    CONSTRAINT fk_order_items_order   FOREIGN KEY (order_id)   REFERENCES orders (id),
    CONSTRAINT fk_order_items_product FOREIGN KEY (product_id) REFERENCES products (id)
);

CREATE TABLE payments (
    id               BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    order_id         BIGINT NOT NULL,
    amount           DECIMAL(14,2) NOT NULL,
    method           VARCHAR(255) NOT NULL,
    status           VARCHAR(255) NOT NULL,
    transaction_id   VARCHAR(255),
    idempotency_key  VARCHAR(255) NOT NULL,
    created_at       DATETIME(6) NOT NULL,
    CONSTRAINT fk_payments_order FOREIGN KEY (order_id) REFERENCES orders (id),
    CONSTRAINT uk_payments_idempotency_key UNIQUE (idempotency_key)
);

CREATE TABLE refresh_tokens (
    id          BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    token       VARCHAR(255) NOT NULL,
    user_id     BIGINT NOT NULL,
    expires_at  DATETIME(6) NOT NULL,
    CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT uk_refresh_tokens_token UNIQUE (token)
);
