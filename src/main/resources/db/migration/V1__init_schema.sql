-- ============================================================
-- V1: Complete schema  (consolidated from V1 – V9)
--
-- Seeds:
--   • System tenant  (id = 0)
--   • System user    (id = 0, role = SYSTEM)
--
-- Roles: SYSTEM | TENANT_ADMIN | USER
-- ============================================================

-- ── 1. Tenants ─────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS tenants (
    id            BIGSERIAL     PRIMARY KEY,
    name          VARCHAR(255)  NOT NULL,
    slug          VARCHAR(100)  UNIQUE NOT NULL,
    description   VARCHAR(500),
    contact_email VARCHAR(255),
    active        BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO tenants (id, name, slug, description, active, created_at)
VALUES (0, 'System', 'system', 'Platform system — not a real storefront', TRUE, CURRENT_TIMESTAMP)
ON CONFLICT (id) DO NOTHING;

-- ── 2. Users ───────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS users (
    id         BIGSERIAL    PRIMARY KEY,
    email      VARCHAR(255) NOT NULL,
    password   VARCHAR(255) NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name  VARCHAR(100) NOT NULL,
    role       VARCHAR(20)  NOT NULL DEFAULT 'USER',
    tenant_id  BIGINT       NOT NULL DEFAULT 1
                            REFERENCES tenants(id) ON DELETE CASCADE,
    created_at TIMESTAMP    NOT NULL,
    updated_at TIMESTAMP,
    CONSTRAINT uq_users_email_tenant UNIQUE (email, tenant_id)
);

-- System user (id = 0). Password = 'System@Internal#0' (bcrypt cost 10).
-- DataInitializer re-syncs this on every startup from application.properties.
INSERT INTO users (id, email, password, first_name, last_name, role, tenant_id, created_at, updated_at)
VALUES (
    0,
    'system@platform.internal',
    '$2a$10$XjEYQ9v8YQ2O5n0z8Dqxje7cHpbD4E5l3K5Q1n2oP3mT4wX6rV8Cy',
    'System', 'Platform', 'SYSTEM', 0,
    CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
)
ON CONFLICT (id) DO NOTHING;

-- Ensure BIGSERIAL sequences never re-use the reserved id = 0
SELECT setval(pg_get_serial_sequence('tenants', 'id'),
              GREATEST(1, nextval(pg_get_serial_sequence('tenants', 'id')) - 1), true);
SELECT setval(pg_get_serial_sequence('users', 'id'),
              GREATEST(1, nextval(pg_get_serial_sequence('users', 'id')) - 1), true);

-- ── 3. Products ────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS products (
    id               BIGSERIAL     PRIMARY KEY,
    name             VARCHAR(255)  NOT NULL,
    description      VARCHAR(1000),
    price            DECIMAL(10,2) NOT NULL,
    stock_quantity   INT           NOT NULL,
    category         VARCHAR(100)  NOT NULL,
    image_url        VARCHAR(500),
    active           BOOLEAN       NOT NULL DEFAULT TRUE,
    discount_percent DECIMAL(5,2)  NOT NULL DEFAULT 0.00,
    tenant_id        BIGINT        NOT NULL DEFAULT 1
                                   REFERENCES tenants(id) ON DELETE CASCADE,
    created_at       TIMESTAMP     NOT NULL,
    updated_at       TIMESTAMP
);

-- ── 4. Carts ───────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS carts (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT    NOT NULL UNIQUE REFERENCES users(id),
    tenant_id  BIGINT    NOT NULL DEFAULT 1
                         REFERENCES tenants(id) ON DELETE CASCADE,
    updated_at TIMESTAMP
);

-- ── 5. Cart Items ──────────────────────────────────────────
CREATE TABLE IF NOT EXISTS cart_items (
    id         BIGSERIAL PRIMARY KEY,
    cart_id    BIGINT    NOT NULL REFERENCES carts(id)    ON DELETE CASCADE,
    product_id BIGINT    NOT NULL REFERENCES products(id),
    quantity   INT       NOT NULL
);

-- ── 6. Orders ──────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS orders (
    id                       BIGSERIAL     PRIMARY KEY,
    user_id                  BIGINT        NOT NULL REFERENCES users(id),
    status                   VARCHAR(20)   NOT NULL DEFAULT 'PENDING',
    total_amount             DECIMAL(10,2) NOT NULL,
    shipping_address         VARCHAR(500),
    stripe_payment_intent_id VARCHAR(255),
    payment_status           VARCHAR(30)   NOT NULL DEFAULT 'UNPAID',
    coupon_code              VARCHAR(50),
    discount_amount          NUMERIC(10,2) NOT NULL DEFAULT 0.00,
    tenant_id                BIGINT        NOT NULL DEFAULT 1
                                           REFERENCES tenants(id) ON DELETE CASCADE,
    created_at               TIMESTAMP     NOT NULL,
    updated_at               TIMESTAMP
);

-- ── 7. Order Items ─────────────────────────────────────────
CREATE TABLE IF NOT EXISTS order_items (
    id         BIGSERIAL     PRIMARY KEY,
    order_id   BIGINT        NOT NULL REFERENCES orders(id)   ON DELETE CASCADE,
    product_id BIGINT        NOT NULL REFERENCES products(id),
    quantity   INT           NOT NULL,
    unit_price DECIMAL(10,2) NOT NULL
);

-- ── 8. Payments ────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS payments (
    id                       BIGSERIAL    PRIMARY KEY,
    order_id                 BIGINT       REFERENCES orders(id) ON DELETE SET NULL,
    stripe_payment_intent_id VARCHAR(255) UNIQUE NOT NULL,
    amount                   NUMERIC(10,2) NOT NULL,
    currency                 VARCHAR(3)   NOT NULL DEFAULT 'inr',
    status                   VARCHAR(50)  NOT NULL DEFAULT 'PENDING',
    created_at               TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at               TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- ── 9. Wishlist Items ──────────────────────────────────────
CREATE TABLE IF NOT EXISTS wishlist_items (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT    NOT NULL REFERENCES users(id)    ON DELETE CASCADE,
    product_id BIGINT    NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    tenant_id  BIGINT    NOT NULL DEFAULT 1
                         REFERENCES tenants(id) ON DELETE CASCADE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_wishlist UNIQUE (user_id, product_id, tenant_id)
);

-- ── 10. Product Reviews ────────────────────────────────────
CREATE TABLE IF NOT EXISTS product_reviews (
    id         BIGSERIAL PRIMARY KEY,
    product_id BIGINT    NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    user_id    BIGINT    NOT NULL REFERENCES users(id)    ON DELETE CASCADE,
    rating     SMALLINT  NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment    TEXT,
    tenant_id  BIGINT    NOT NULL DEFAULT 1
                         REFERENCES tenants(id) ON DELETE CASCADE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_review UNIQUE (product_id, user_id, tenant_id)
);

-- ── 11. Coupons ────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS coupons (
    id               BIGSERIAL     PRIMARY KEY,
    code             VARCHAR(50)   NOT NULL,
    discount_type    VARCHAR(20)   NOT NULL CHECK (discount_type IN ('PERCENTAGE', 'FIXED')),
    discount_value   NUMERIC(10,2) NOT NULL,
    min_order_amount NUMERIC(10,2) NOT NULL DEFAULT 0.00,
    max_uses         INT,
    use_count        INT           NOT NULL DEFAULT 0,
    active           BOOLEAN       NOT NULL DEFAULT TRUE,
    expires_at       TIMESTAMP,
    tenant_id        BIGINT        NOT NULL DEFAULT 1
                                   REFERENCES tenants(id) ON DELETE CASCADE,
    created_at       TIMESTAMP     NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_coupons_code_tenant UNIQUE (code, tenant_id)
);

-- ── 12. Password Reset Tokens ──────────────────────────────
CREATE TABLE IF NOT EXISTS password_reset_tokens (
    id         BIGSERIAL    PRIMARY KEY,
    user_id    BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token      VARCHAR(255) UNIQUE NOT NULL,
    expires_at TIMESTAMP    NOT NULL,
    used       BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- ── Indexes ────────────────────────────────────────────────
CREATE INDEX IF NOT EXISTS idx_users_email              ON users(email);
CREATE INDEX IF NOT EXISTS idx_users_tenant             ON users(tenant_id);

CREATE INDEX IF NOT EXISTS idx_products_category_active ON products(category, active);
CREATE INDEX IF NOT EXISTS idx_products_price           ON products(price);
CREATE INDEX IF NOT EXISTS idx_products_active          ON products(active);
CREATE INDEX IF NOT EXISTS idx_products_tenant          ON products(tenant_id);

CREATE INDEX IF NOT EXISTS idx_carts_user_id            ON carts(user_id);
CREATE INDEX IF NOT EXISTS idx_carts_tenant             ON carts(tenant_id);

CREATE INDEX IF NOT EXISTS idx_cart_items_cart_id       ON cart_items(cart_id);

CREATE INDEX IF NOT EXISTS idx_orders_user_id           ON orders(user_id);
CREATE INDEX IF NOT EXISTS idx_orders_status            ON orders(status);
CREATE INDEX IF NOT EXISTS idx_orders_created_at        ON orders(created_at DESC);
CREATE INDEX IF NOT EXISTS idx_orders_tenant            ON orders(tenant_id);

CREATE INDEX IF NOT EXISTS idx_order_items_order_id     ON order_items(order_id);

CREATE INDEX IF NOT EXISTS idx_payments_order_id        ON payments(order_id);
CREATE INDEX IF NOT EXISTS idx_payments_intent          ON payments(stripe_payment_intent_id);

CREATE INDEX IF NOT EXISTS idx_wishlist_user            ON wishlist_items(user_id);
CREATE INDEX IF NOT EXISTS idx_wishlist_items_tenant    ON wishlist_items(tenant_id);

CREATE INDEX IF NOT EXISTS idx_reviews_product          ON product_reviews(product_id);
CREATE INDEX IF NOT EXISTS idx_product_reviews_tenant   ON product_reviews(tenant_id);

CREATE INDEX IF NOT EXISTS idx_coupons_code             ON coupons(code);
CREATE INDEX IF NOT EXISTS idx_coupons_tenant           ON coupons(tenant_id);

CREATE INDEX IF NOT EXISTS idx_reset_token              ON password_reset_tokens(token);
CREATE INDEX IF NOT EXISTS idx_reset_token_uid          ON password_reset_tokens(user_id);