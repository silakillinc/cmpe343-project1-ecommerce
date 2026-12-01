-- =====================================================================
-- CMPE 343 - Project 1 : Terminal E-Commerce Application
-- Ortak veritabani TASLAGI (grup onayina sunulmak icin)
-- Karakter seti utf8mb4: Turkce karakterler (ç, ğ, ı, ö, ş, ü) desteklenir.
-- Bos ve onceden olusturulmus ecommerce_db semasina bir kez yukleyin.
-- macOS: /usr/local/mysql/bin/mysql -h 127.0.0.1 -u myuser -p ecommerce_db < schema.sql
-- =====================================================================

USE ecommerce_db;
SET NAMES utf8mb4;

-- ---------------------------------------------------------------------
-- 1) USERS : tum kullanicilar (Customer, Seller, Admin)
--    Her yeni kayit CUSTOMER olarak baslar. Saticilik basvurusu
--    seller_status alaninda tutulur, Admin onaylayinca role SELLER olur.
-- ---------------------------------------------------------------------
CREATE TABLE users (
    user_id        INT          NOT NULL AUTO_INCREMENT,
    username       VARCHAR(30)  NOT NULL UNIQUE,
    password_hash  VARCHAR(255) NOT NULL,
    name           VARCHAR(50)  NOT NULL,
    surname        VARCHAR(50)  NOT NULL,
    email          VARCHAR(100) NOT NULL UNIQUE,
    role           ENUM('CUSTOMER','SELLER','ADMIN') NOT NULL DEFAULT 'CUSTOMER',
    seller_status  ENUM('NONE','PENDING','APPROVED','REJECTED') NOT NULL DEFAULT 'NONE',
    created_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_turkish_ci;

-- ---------------------------------------------------------------------
-- 2) CATEGORIES : tam olarak 3 kategori
-- ---------------------------------------------------------------------
CREATE TABLE categories (
    category_id  INT         NOT NULL AUTO_INCREMENT,
    name         VARCHAR(50) NOT NULL UNIQUE,
    PRIMARY KEY (category_id),
    CHECK (name COLLATE utf8mb4_bin IN (
        'Home and Furniture', 'Stationery and Office', 'Electronics'
    ))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_turkish_ci;

-- ---------------------------------------------------------------------
-- 3) PRODUCTS : her urun tek bir saticiya ve tek bir kategoriye aittir.
--    Urun puani (rating) ratings tablosundaki puanlarin ortalamasidir,
--    sorgularda AVG(score) ile hesaplanir (tekrarli veri tutulmaz).
--    is_active = FALSE : satici urunu sildi ama eski siparislerde
--    gorunmeye devam etmeli (soft delete).
-- ---------------------------------------------------------------------
CREATE TABLE products (
    product_id         INT           NOT NULL AUTO_INCREMENT,
    seller_id          INT           NOT NULL,
    category_id        INT           NOT NULL,
    name               VARCHAR(100)  NOT NULL,
    description        VARCHAR(255),
    price              DECIMAL(10,2) NOT NULL,
    vat_rate           DECIMAL(5,2)  NOT NULL DEFAULT 20.00,   -- yuzde (%)
    stock_quantity     INT           NOT NULL DEFAULT 0,
    product_condition  ENUM('NEW','SECOND_HAND') NOT NULL DEFAULT 'NEW',
    is_active          BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at         TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (product_id),
    FOREIGN KEY (seller_id)   REFERENCES users (user_id),
    FOREIGN KEY (category_id) REFERENCES categories (category_id),
    CHECK (price >= 0),
    CHECK (vat_rate >= 0 AND vat_rate <= 100),
    CHECK (stock_quantity >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_turkish_ci;

-- ---------------------------------------------------------------------
-- 4) CART_ITEMS : kullanicinin sepeti
-- ---------------------------------------------------------------------
CREATE TABLE cart_items (
    user_id     INT NOT NULL,
    product_id  INT NOT NULL,
    quantity    INT NOT NULL,
    PRIMARY KEY (user_id, product_id),
    FOREIGN KEY (user_id)    REFERENCES users (user_id),
    FOREIGN KEY (product_id) REFERENCES products (product_id),
    CHECK (quantity > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_turkish_ci;

-- ---------------------------------------------------------------------
-- 5) COUPONS : her tamamlanan siparis 1 kupon hakki verir.
--    PERCENT -> discount_value yuzdedir, FIXED -> TL tutaridir.
-- ---------------------------------------------------------------------
CREATE TABLE coupons (
    coupon_id        INT           NOT NULL AUTO_INCREMENT,
    user_id          INT           NOT NULL,
    code             VARCHAR(20)   NOT NULL UNIQUE,
    discount_type    ENUM('PERCENT','FIXED') NOT NULL,
    discount_value   DECIMAL(10,2) NOT NULL,
    min_cart_total   DECIMAL(10,2) NOT NULL DEFAULT 0,
    is_used          BOOLEAN       NOT NULL DEFAULT FALSE,
    created_at       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (coupon_id),
    FOREIGN KEY (user_id) REFERENCES users (user_id),
    CHECK (discount_value > 0),
    CHECK (discount_type <> 'PERCENT' OR discount_value <= 100),
    CHECK (min_cart_total >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_turkish_ci;

-- ---------------------------------------------------------------------
-- 6) ORDERS : tamamlanan siparisler (odeme sadece Kapida Odeme / COD).
--    Kurye sistemi yok, tamamlanan siparis teslim edilmis sayilir.
--    coupon_id: checkout sirasinda harcanan kupon.
--    coupon_reward_claimed: bu siparisin odul hakki kullanildi mi?
--    Kupon olusturma ile hakki kullanildi isaretleme ayni transaction icinde yapilir.
-- ---------------------------------------------------------------------
CREATE TABLE orders (
    order_id        INT           NOT NULL AUTO_INCREMENT,
    customer_id     INT           NOT NULL,
    coupon_id       INT           NULL UNIQUE,
    subtotal        DECIMAL(10,2) NOT NULL,   -- KDV haric urun toplami
    vat_total       DECIMAL(10,2) NOT NULL,
    shipping_fee    DECIMAL(10,2) NOT NULL,
    discount        DECIMAL(10,2) NOT NULL DEFAULT 0,
    total           DECIMAL(10,2) NOT NULL,
    payment_method  ENUM('COD')   NOT NULL DEFAULT 'COD',
    status          ENUM('DELIVERED') NOT NULL DEFAULT 'DELIVERED',
    coupon_reward_claimed   BOOLEAN       NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (order_id),
    FOREIGN KEY (customer_id) REFERENCES users (user_id),
    FOREIGN KEY (coupon_id)   REFERENCES coupons (coupon_id),
    CHECK (subtotal >= 0 AND vat_total >= 0 AND shipping_fee >= 0
           AND discount >= 0 AND total >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_turkish_ci;

-- ---------------------------------------------------------------------
-- 7) ORDER_ITEMS : siparisteki urunler. Fiyat ve KDV satin alma
--    anindaki degerle saklanir (urun fiyati sonradan degisebilir).
--    Alici kimligi: orders.customer_id.
--    Satis gecmisi: order_items.product_id ile products.product_id uzerinden
--    products.seller_id okunur. Urun sahibi degistirilmez; silme pasife alir.
-- ---------------------------------------------------------------------
CREATE TABLE order_items (
    order_item_id  INT           NOT NULL AUTO_INCREMENT,
    order_id       INT           NOT NULL,
    product_id     INT           NOT NULL,
    quantity       INT           NOT NULL,
    unit_price     DECIMAL(10,2) NOT NULL,
    vat_rate       DECIMAL(5,2)  NOT NULL,
    PRIMARY KEY (order_item_id),
    FOREIGN KEY (order_id)   REFERENCES orders (order_id),
    FOREIGN KEY (product_id) REFERENCES products (product_id),
    CHECK (quantity > 0),
    CHECK (unit_price >= 0),
    CHECK (vat_rate BETWEEN 0 AND 100)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_turkish_ci;

-- ---------------------------------------------------------------------
-- 8) RATINGS : sadece urunu satin almis musteri puan verebilir (1-5).
--    Bir kullanici bir urune bir kez puan verir.
-- ---------------------------------------------------------------------
CREATE TABLE ratings (
    rating_id   INT          NOT NULL AUTO_INCREMENT,
    product_id  INT          NOT NULL,
    user_id     INT          NOT NULL,
    score       TINYINT      NOT NULL,
    comment     VARCHAR(255),
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (rating_id),
    UNIQUE (product_id, user_id),
    FOREIGN KEY (product_id) REFERENCES products (product_id),
    FOREIGN KEY (user_id)    REFERENCES users (user_id),
    CHECK (score BETWEEN 1 AND 5)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_turkish_ci;

-- ---------------------------------------------------------------------
-- 9) ACCOUNT_CHANGES : hesap ayari degisiklikleri (geri alma / undo icin)
-- ---------------------------------------------------------------------
CREATE TABLE account_changes (
    change_id   INT          NOT NULL AUTO_INCREMENT,
    user_id     INT          NOT NULL,
    field_name  VARCHAR(30)  NOT NULL,     -- orn. 'name', 'email', 'password_hash'
    old_value   VARCHAR(255),
    new_value   VARCHAR(255),
    is_undone   BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (change_id),
    FOREIGN KEY (user_id) REFERENCES users (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_turkish_ci;

-- ---------------------------------------------------------------------
-- 10) ADMIN_ACTIONS : admin islemleri (saticilik onay/red), undo icin
-- ---------------------------------------------------------------------
CREATE TABLE admin_actions (
    action_id       INT          NOT NULL AUTO_INCREMENT,
    admin_id        INT          NOT NULL,
    action_type     VARCHAR(30)  NOT NULL,   -- 'APPROVE_SELLER' / 'REJECT_SELLER'
    target_user_id  INT          NOT NULL,
    old_role        VARCHAR(20),
    old_status      VARCHAR(20),
    is_undone       BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (action_id),
    FOREIGN KEY (admin_id)       REFERENCES users (user_id),
    FOREIGN KEY (target_user_id) REFERENCES users (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_turkish_ci;

-- =====================================================================
-- ORNEK VERILER
-- =====================================================================

-- Sifreler PBKDF2WithHmacSHA256 ile hashlenmistir (65536 tur, 16 byte salt).
-- Bicim: PBKDF2$<tur>$<salt_base64>$<hash_base64>
-- Duz sifreler: cust/cust, sell/sell, admin/admin, sell2/sell2
START TRANSACTION;

INSERT INTO users (user_id, username, password_hash, name, surname, email, role, seller_status)
VALUES
   (1, 'cust', 'PBKDF2$65536$RbIl1ieexrTxwA9uS8Fb7A==$9o7HmCcx01P7kdR6Mpf/MLzGrYvq2u+NFRXBwyHqdWs=', 'Göktuğ', 'Ateş',    'cust@example.com',  'CUSTOMER', 'NONE'),
   (2, 'sell', 'PBKDF2$65536$tr81+wEybuW0xDveDPiFEQ==$K7Qt7ylQudER/oyjmFTbr2Cf3DwrlFITQ+Nd3Y7/qdA=', 'Şule',   'Çelik',   'sell@example.com',  'SELLER',   'APPROVED'),
   (3, 'admin', 'PBKDF2$65536$mVX7L5vjWws8il1B4Kae3Q==$rNUsb7QVdABb/SWs+xHuJ8k1SgEbsE6AkC+u/TITXZ8=', 'Ömer',   'Yılmaz',  'admin@example.com', 'ADMIN',    'NONE'),
   (4, 'sell2', 'PBKDF2$65536$qaj/q0esLT52zco0i52qXw==$zd1zUi9tkbcg1H/bsjX1dSWwjzXoZn4bfYNUxDiKKOg=', 'İpek',   'Güneş',   'sell2@example.com', 'SELLER',   'APPROVED');

INSERT INTO categories (category_id, name)
VALUES
   (1, 'Home and Furniture'),
   (2, 'Stationery and Office'),
   (3, 'Electronics');

-- 45 urun: her kategoride 15. seller_id 2 = sell, 4 = sell2
-- Kolonlar: seller, kategori, ad, aciklama, fiyat, KDV %, stok, durum
INSERT INTO products (product_id, seller_id, category_id, name, description, price, vat_rate, stock_quantity, product_condition)
VALUES
   -- Home and Furniture (category_id = 1)
   (1, 2, 1, 'Ahşap Yemek Masası',       '6 kişilik, meşe kaplama',          4500.00, 20, 5,  'NEW'),
   (2, 2, 1, 'Çalışma Sandalyesi',       'Ayarlanabilir sırt desteği',       1850.00, 20, 12, 'NEW'),
   (3, 2, 1, 'Üçlü Koltuk',              'Gri kumaş, yataklı',               9200.00, 20, 3,  'NEW'),
   (4, 2, 1, 'Kitaplık',                 '5 raflı, beyaz',                   1250.00, 20, 8,  'NEW'),
   (5, 2, 1, 'Gece Lambası',             'Ahşap gövdeli, sıcak ışık',         350.00, 20, 25, 'NEW'),
   (6, 2, 1, 'Pamuk Nevresim Takımı',    'Çift kişilik, %100 pamuk',          899.90, 10, 30, 'NEW'),
   (7, 2, 1, 'Halı 160x230',             'Makinede yıkanabilir',             1599.00, 20, 10, 'NEW'),
   (8, 2, 1, 'Duvar Saati',              'Sessiz mekanizma, 30 cm',           275.50, 20, 40, 'NEW'),
   (9, 4, 1, 'Ayakkabılık',              '3 kapaklı, ceviz renk',            1100.00, 20, 6,  'SECOND_HAND'),
   (10, 4, 1, 'Sehpa',                    'Cam tablalı orta sehpa',            780.00, 20, 9,  'SECOND_HAND'),
   (11, 4, 1, 'Mutfak Tabureleri (2li)',  'Metal ayaklı, ahşap oturak',        640.00, 20, 15, 'NEW'),
   (12, 4, 1, 'Perde Seti',               'Tül + fon, 2 kanat',                720.00, 20, 18, 'NEW'),
   (13, 4, 1, 'Çiçeklik',                 'Seramik saksı standı',              210.00, 20, 22, 'NEW'),
   (14, 4, 1, 'Gardırop',                 '2 kapılı, aynalı',                 5300.00, 20, 2,  'SECOND_HAND'),
   (15, 4, 1, 'Banyo Dolabı',             'Suya dayanıklı, aynalı',           1980.00, 20, 4,  'NEW'),

   -- Stationery and Office (category_id = 2)
   (16, 2, 2, 'Kareli Defter A4',         '120 yaprak, spiralli',               65.00, 10, 200, 'NEW'),
   (17, 2, 2, 'Tükenmez Kalem (10lu)',    'Mavi, 0.7 mm',                       89.90, 10, 150, 'NEW'),
   (18, 2, 2, 'Kurşun Kalem Seti',        'HB-2B-4B, 12 adet',                  74.50, 10, 120, 'NEW'),
   (19, 2, 2, 'Fosforlu Kalem (6lı)',     'Karışık renkler',                    99.00, 10, 90,  'NEW'),
   (20, 2, 2, 'Zımba Makinesi',           '24/6 zımba teli uyumlu',            145.00, 20, 60,  'NEW'),
   (21, 2, 2, 'Dosya Klasörü',            'Geniş, A4, 10 adet',                189.00, 20, 75,  'NEW'),
   (22, 2, 2, 'Yapışkan Not Kağıdı',      '76x76 mm, 400 yaprak',               55.00, 20, 300, 'NEW'),
   (23, 2, 2, 'Hesap Makinesi',           '12 haneli, güneş enerjili',         260.00, 20, 40,  'NEW'),
   (24, 4, 2, 'Ofis Masası',              '120x60 cm, kablo kanallı',         2750.00, 20, 7,   'NEW'),
   (25, 4, 2, 'Masa Düzenleyici',         'Bambu, 5 bölmeli',                  310.00, 20, 35,  'NEW'),
   (26, 4, 2, 'Beyaz Tahta 60x90',        'Manyetik, kalem dahil',             540.00, 20, 20,  'NEW'),
   (27, 4, 2, 'Silgi (5li)',              'Toz bırakmayan',                     35.00, 10, 250, 'NEW'),
   (28, 4, 2, 'Makas',                    'Paslanmaz çelik, 21 cm',             79.00, 20, 80,  'NEW'),
   (29, 4, 2, 'Laminasyon Makinesi',      'A4, 2 silindirli',                  890.00, 20, 5,   'SECOND_HAND'),
   (30, 4, 2, 'Ajanda 2027',              'Günlük, ciltli',                    180.00, 10, 100, 'NEW'),

   -- Electronics (category_id = 3)
   (31, 2, 3, 'Kablosuz Mouse',           '2.4 GHz, sessiz tık',               349.00, 20, 50, 'NEW'),
   (32, 2, 3, 'Mekanik Klavye',           'Türkçe Q, kırmızı switch',         1450.00, 20, 20, 'NEW'),
   (33, 2, 3, 'USB-C Şarj Aleti 65W',     'GaN, hızlı şarj',                   699.00, 20, 45, 'NEW'),
   (34, 2, 3, 'Bluetooth Kulaklık',       'Gürültü engelleme',                2399.00, 20, 15, 'NEW'),
   (35, 2, 3, '27 inç Monitör',           'IPS, 75 Hz',                       5999.00, 20, 6,  'NEW'),
   (36, 2, 3, 'Harici SSD 1TB',           'USB 3.2',                          2899.00, 20, 10, 'NEW'),
   (37, 2, 3, 'Web Kamerası',             '1080p, mikrofonlu',                 899.00, 20, 18, 'NEW'),
   (38, 2, 3, 'Akıllı Saat',              'Nabız ve uyku takibi',             3499.00, 20, 8,  'SECOND_HAND'),
   (39, 4, 3, 'Dizüstü Bilgisayar',       '16 GB RAM, 512 GB SSD',           32999.00, 20, 3,  'NEW'),
   (40, 4, 3, 'Tablet 10 inç',            '128 GB, Wi-Fi',                    8999.00, 20, 5,  'SECOND_HAND'),
   (41, 4, 3, 'Powerbank 20000 mAh',      'Çift USB çıkışlı',                  899.00, 20, 30, 'NEW'),
   (42, 4, 3, 'Bluetooth Hoparlör',       'Su geçirmez, 10 saat pil',         1299.00, 20, 14, 'NEW'),
   (43, 4, 3, 'HDMI Kablo 2m',            '4K destekli',                       149.00, 20, 100,'NEW'),
   (44, 4, 3, 'Akıllı Priz',              'Wi-Fi, uygulama kontrollü',         399.00, 20, 25, 'NEW'),
   (45, 4, 3, 'Oyun Konsolu',             '2 kollu, 1 TB',                   18500.00, 20, 2,  'SECOND_HAND');

-- Demo kargo ucreti 49.90 TL. KDV dahil, kupon oncesi urun toplami
-- 500 TL veya uzerindeyse kargo ucretsizdir.
-- Siparis 1: cust -> Kablosuz Mouse x2 (sell)
-- Siparis 2: cust -> Kareli Defter x3 (sell) + Ajanda 2027 x1 (sell2)
INSERT INTO orders (order_id, customer_id, subtotal, vat_total, shipping_fee, discount, total)
VALUES
   (1, 1, 698.00, 139.60, 0.00, 0.00, 837.60),
   (2, 1, 375.00,  37.50, 49.90, 0.00, 462.40);

INSERT INTO order_items (order_id, product_id, quantity, unit_price, vat_rate)
VALUES
   (1, 31, 2, 349.00, 20),
   (2, 16, 3,  65.00, 10),
   (2, 30, 1, 180.00, 10);

-- Satilan urunlerin stogunu dus
UPDATE products SET stock_quantity = stock_quantity - 2 WHERE product_id = 31;
UPDATE products SET stock_quantity = stock_quantity - 3 WHERE product_id = 16;
UPDATE products SET stock_quantity = stock_quantity - 1 WHERE product_id = 30;

INSERT INTO ratings (product_id, user_id, score, comment)
VALUES
   (31, 1, 5, 'Çok rahat, tavsiye ederim'),
   (16, 1, 4, 'Kağıt kalitesi iyi');

COMMIT;
