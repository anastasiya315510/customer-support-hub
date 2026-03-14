-- init.sql: use caching_sha2_password to avoid sha256_password deprecation warning
-- (Runs only on first DB init. If you already have mysql_data, run these manually or remove the volume.)

-- Ensure root uses caching_sha2_password
ALTER USER 'root'@'localhost' IDENTIFIED WITH caching_sha2_password BY 'rootsecret';
ALTER USER 'root'@'%' IDENTIFIED WITH caching_sha2_password BY 'rootsecret';

-- App user for the Spring Boot application
CREATE USER IF NOT EXISTS 'app'@'%' IDENTIFIED WITH caching_sha2_password BY 'appsecret';
GRANT ALL PRIVILEGES ON customer_support.* TO 'app'@'%';

FLUSH PRIVILEGES;