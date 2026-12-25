-- Local development only.
-- The MySQL image creates techstore_users and techstore_user from the
-- MYSQL_* environment variables. This script additionally creates the
-- product, cart and order service databases and grants the same local
-- user access to each one. Each microservice still owns only its own
-- database; they never read each other's tables.
--
-- The root docker-compose.yml db-init service runs this script on
-- every startup, so existing MySQL volumes from the earlier hybrid
-- stack get the new databases automatically without deleting local
-- data. The statements are idempotent and safe to run repeatedly.

CREATE DATABASE IF NOT EXISTS techstore_products;
CREATE DATABASE IF NOT EXISTS techstore_carts;
CREATE DATABASE IF NOT EXISTS techstore_orders;

GRANT ALL PRIVILEGES ON techstore_products.* TO 'techstore_user'@'%';
GRANT ALL PRIVILEGES ON techstore_carts.* TO 'techstore_user'@'%';
GRANT ALL PRIVILEGES ON techstore_orders.* TO 'techstore_user'@'%';
