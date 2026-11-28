-- Chapter 1: a small relational database for one day of Northwind sales (synthetic data).
-- Run from this folder:  sqlite3 shop.db < make_shop_db.sql
CREATE TABLE stores   (store_id TEXT PRIMARY KEY, store_name TEXT NOT NULL, region TEXT NOT NULL);
CREATE TABLE products (product_id TEXT PRIMARY KEY, product_name TEXT NOT NULL, category TEXT NOT NULL, unit_price REAL NOT NULL);
CREATE TABLE sales    (transaction_id TEXT, sold_at TEXT, store_id TEXT REFERENCES stores(store_id),
                       product_id TEXT REFERENCES products(product_id), customer_id TEXT, quantity INTEGER, unit_price REAL);
.mode csv
.import --skip 1 ../retail-pipeline/data/stores.csv stores
.import --skip 1 ../retail-pipeline/data/products.csv products
.import --skip 1 ../retail-pipeline/data/landing/sales_2026-11-09.csv sales
