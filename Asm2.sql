-- =========================================================================
-- KH?I T?O CÕ S? D? LI?U T? Ð?U: ASM2_Java5
-- =========================================================================

USE master;
GO

-- 1. XÓA DATABASE C? (N?U ÐANG T?N T?I)
IF EXISTS (SELECT 1 FROM sys.databases WHERE name = 'ASM2_Java5')
BEGIN
    ALTER DATABASE ASM2_Java5 SET SINGLE_USER WITH ROLLBACK IMMEDIATE;
    DROP DATABASE ASM2_Java5;
END;
GO

-- 2. T?O M?I DATABASE
CREATE DATABASE ASM2_Java5;
GO

USE ASM2_Java5;
GO

-- =========================================================================
-- 3. T?O CÁC B?NG D? LI?U
-- =========================================================================

-- 3.1. B?NG USERS (Ngý?i dùng & Qu?n tr? viên)
CREATE TABLE dbo.users (
    user_id INT IDENTITY(1,1) PRIMARY KEY,
    full_name NVARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    phone VARCHAR(20) NULL,
    address NVARCHAR(255) NULL,
    role INT NOT NULL DEFAULT 0 CONSTRAINT chk_users_role CHECK (role >= 0), -- 0: Khách hàng, 1: Qu?n tr? viên
    is_active BIT NOT NULL DEFAULT 1,
    lock_reason NVARCHAR(500) NULL, -- L? do khóa tài kho?n
    created_at DATETIME2 NOT NULL DEFAULT SYSUTCDATETIME()
);
GO

-- 3.2. B?NG CATEGORIES (Danh m?c s?n ph?m)
CREATE TABLE dbo.categories (
    category_id INT IDENTITY(1,1) PRIMARY KEY,
    category_name NVARCHAR(100) NOT NULL,
    is_active BIT NOT NULL DEFAULT 1
);
GO

-- 3.3. B?NG PRODUCTS (S?n ph?m)
CREATE TABLE dbo.products (
    product_id INT IDENTITY(1,1) PRIMARY KEY,
    category_id INT NOT NULL,
    product_name NVARCHAR(200) NOT NULL,
    description NVARCHAR(MAX) NULL,
    price DECIMAL(18,2) NOT NULL CONSTRAINT chk_products_price CHECK (price >= 0),
    quantity INT NOT NULL DEFAULT 0 CONSTRAINT chk_products_quantity CHECK (quantity >= 0), -- T?ng t?n kho c?a t?t c? size
    image_url VARCHAR(500) NULL,
    is_active BIT NOT NULL DEFAULT 1,
    created_at DATETIME2 NOT NULL DEFAULT SYSUTCDATETIME(),

    CONSTRAINT fk_products_categories
        FOREIGN KEY (category_id)
        REFERENCES dbo.categories(category_id)
);
GO

-- 3.4. B?NG PRODUCT_SIZES (Qu?n l? s? lý?ng t?n kho theo t?ng kích c?)
CREATE TABLE dbo.product_sizes (
    size_id INT IDENTITY(1,1) PRIMARY KEY,
    product_id INT NOT NULL,
    size_name NVARCHAR(50) NOT NULL, -- 'S', 'M', 'L', 'XL', '2XL',...
    quantity INT NOT NULL DEFAULT 0 CONSTRAINT chk_product_sizes_quantity CHECK (quantity >= 0),

    CONSTRAINT fk_product_sizes_products
        FOREIGN KEY (product_id)
        REFERENCES dbo.products(product_id)
        ON DELETE CASCADE
);
GO

-- 3.5. B?NG CARTS (Gi? hàng)
CREATE TABLE dbo.carts (
    cart_id INT IDENTITY(1,1) PRIMARY KEY,
    user_id INT NOT NULL UNIQUE,

    CONSTRAINT fk_carts_users
        FOREIGN KEY (user_id)
        REFERENCES dbo.users(user_id)
        ON DELETE CASCADE
);
GO

-- 3.6. B?NG CART_ITEMS (Chi ti?t gi? hàng)
CREATE TABLE dbo.cart_items (
    cart_item_id INT IDENTITY(1,1) PRIMARY KEY,
    cart_id INT NOT NULL,
    product_id INT NOT NULL,
    quantity INT NOT NULL CONSTRAINT chk_cart_items_quantity CHECK (quantity > 0),

    CONSTRAINT uq_cart_items_cart_product
        UNIQUE (cart_id, product_id),

    CONSTRAINT fk_cart_items_carts
        FOREIGN KEY (cart_id)
        REFERENCES dbo.carts(cart_id)
        ON DELETE CASCADE,

    CONSTRAINT fk_cart_items_products
        FOREIGN KEY (product_id)
        REFERENCES dbo.products(product_id)
        ON DELETE CASCADE
);
GO

-- 3.7. B?NG ORDERS (Ðõn hàng)
CREATE TABLE dbo.orders (
    order_id INT IDENTITY(1,1) PRIMARY KEY,
    user_id INT NOT NULL,
    total_amount DECIMAL(18,2) NOT NULL CONSTRAINT chk_orders_total_amount CHECK (total_amount >= 0),
    status INT NOT NULL DEFAULT 1 CONSTRAINT chk_orders_status CHECK (status BETWEEN 1 AND 6),
    -- 1: Ch? xác nh?n, 2: C?a hàng ð? xác nh?n, 3: Ðang v?n chuy?n, 4: Ð? giao hàng, 5: Hoàn thành, 6: Ð? h?y
    payment_method INT NOT NULL DEFAULT 0, -- 0: COD, 1: VNPAY, 2: MOMO
    payment_status INT NOT NULL DEFAULT 0, -- 0: Chýa thanh toán, 1: Ð? thanh toán
    shipping_name NVARCHAR(100) NOT NULL,
    shipping_phone VARCHAR(20) NOT NULL,
    shipping_address NVARCHAR(255) NOT NULL,
    note NVARCHAR(500) NULL,
    cancel_reason NVARCHAR(500) NULL, -- L? do h?y ðõn
    created_at DATETIME2 NOT NULL DEFAULT SYSUTCDATETIME(),
    updated_at DATETIME2 NOT NULL DEFAULT SYSUTCDATETIME(),

    CONSTRAINT fk_orders_users
        FOREIGN KEY (user_id)
        REFERENCES dbo.users(user_id)
);
GO

-- 3.8. B?NG ORDER_ITEMS (Chi ti?t m?t hàng ð? ð?t)
CREATE TABLE dbo.order_items (
    order_item_id INT IDENTITY(1,1) PRIMARY KEY,
    order_id INT NOT NULL,
    product_id INT NOT NULL,
    size_name NVARCHAR(50) NULL, -- Size món hàng khách mua
    price DECIMAL(18,2) NOT NULL CONSTRAINT chk_order_items_price CHECK (price >= 0),
    quantity INT NOT NULL CONSTRAINT chk_order_items_quantity CHECK (quantity > 0),
    total_price AS (price * quantity),

    CONSTRAINT fk_order_items_orders
        FOREIGN KEY (order_id)
        REFERENCES dbo.orders(order_id)
        ON DELETE CASCADE,

    CONSTRAINT fk_order_items_products
        FOREIGN KEY (product_id)
        REFERENCES dbo.products(product_id)
);
GO

-- =========================================================================
-- 4. T?O DUY NH?T 1 TÀI KHO?N ADMIN
-- =========================================================================
INSERT INTO dbo.users (full_name, email, password_hash, phone, address, role, is_active)
VALUES (N'Qu?n Tr? Viên', 'admin@gmail.com', '123456', '0901234567', N'C?n Thõ', 1, 1);
GO