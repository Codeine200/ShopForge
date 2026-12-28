
-- =====================================================
-- V1: Create ShopForge Catalog tables
-- Database: PostgreSQL
-- =====================================================


-- =====================================================
-- 1. Sequences
-- =====================================================

CREATE SEQUENCE IF NOT EXISTS products_id_seq
    START WITH 1
    INCREMENT BY 1;

CREATE SEQUENCE IF NOT EXISTS categories_id_seq
    START WITH 1
    INCREMENT BY 1;

CREATE SEQUENCE IF NOT EXISTS product_images_id_seq
    START WITH 1
    INCREMENT BY 1;


-- =====================================================
-- 2. Products
-- =====================================================

CREATE TABLE IF NOT EXISTS products
(
    id          BIGINT PRIMARY KEY DEFAULT nextval('products_id_seq'),
    name        VARCHAR(255) NOT NULL,
    slug        VARCHAR(255) NOT NULL UNIQUE,
    description TEXT,
    price       NUMERIC(12, 2) NOT NULL,
    status      VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    created_at  TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_products_price
        CHECK (price >= 0),

    CONSTRAINT chk_products_status
        CHECK (status IN ('DRAFT', 'ACTIVE', 'ARCHIVED'))
);

ALTER SEQUENCE products_id_seq OWNED BY products.id;


-- =====================================================
-- 3. Categories
-- =====================================================

CREATE TABLE IF NOT EXISTS categories
(
    id          BIGINT PRIMARY KEY DEFAULT nextval('categories_id_seq'),
    name        VARCHAR(255) NOT NULL,
    slug        VARCHAR(255) NOT NULL UNIQUE,
    description TEXT,
    parent_id   BIGINT REFERENCES categories(id),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER SEQUENCE categories_id_seq OWNED BY categories.id;


-- =====================================================
-- 4. Product categories (Many-to-Many)
-- =====================================================

CREATE TABLE IF NOT EXISTS product_categories
(
    product_id  BIGINT NOT NULL
        REFERENCES products(id) ON DELETE CASCADE,

    category_id BIGINT NOT NULL
        REFERENCES categories(id) ON DELETE CASCADE,

    PRIMARY KEY (product_id, category_id)
);


-- =====================================================
-- 5. Product inventory
-- =====================================================

CREATE TABLE IF NOT EXISTS product_inventory
(
    product_id        BIGINT PRIMARY KEY
        REFERENCES products(id) ON DELETE CASCADE,

    quantity_on_hand  INTEGER NOT NULL DEFAULT 0,
    quantity_reserved INTEGER NOT NULL DEFAULT 0,

    CONSTRAINT chk_inventory_on_hand
        CHECK (quantity_on_hand >= 0),

    CONSTRAINT chk_inventory_reserved
        CHECK (quantity_reserved >= 0),

    CONSTRAINT chk_inventory_reserved_limit
        CHECK (quantity_reserved <= quantity_on_hand)
);


-- =====================================================
-- 6. Product images
-- =====================================================

CREATE TABLE IF NOT EXISTS product_images
(
    id         BIGINT PRIMARY KEY DEFAULT nextval('product_images_id_seq'),
    product_id BIGINT NOT NULL
        REFERENCES products(id) ON DELETE CASCADE,

    image_url  TEXT NOT NULL,
    position   INTEGER NOT NULL DEFAULT 0,
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,

    CONSTRAINT chk_product_images_position
        CHECK (position >= 0)
);

ALTER SEQUENCE product_images_id_seq OWNED BY product_images.id;


-- =====================================================
-- 7. Indexes
-- =====================================================

CREATE INDEX IF NOT EXISTS idx_products_status
    ON products(status);

CREATE INDEX IF NOT EXISTS idx_categories_parent_id
    ON categories(parent_id);

CREATE INDEX IF NOT EXISTS idx_product_categories_category_id
    ON product_categories(category_id);

CREATE INDEX IF NOT EXISTS idx_product_images_product_id
    ON product_images(product_id);

-- Only one primary image per product
CREATE UNIQUE INDEX IF NOT EXISTS idx_product_images_primary
    ON product_images(product_id)
    WHERE is_primary = TRUE;
