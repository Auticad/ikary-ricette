-- =====================================================================
-- init-ikary-db.sql
-- Crea il database e l'utente applicativo del progetto "ikary"
-- nel container Docker "mysql_9" (MySQL 9, porta host 3310).
--
-- Quando serve: prima del primo avvio, o dopo aver ricreato il container o il suo volume.
-- È idempotente: si può rilanciare senza errori né effetti collaterali.
-- Non tocca altri database o utenti presenti sullo stesso server.
--
-- Con docker compose (docker-compose.yml nella radice) NON serve: database e utente
-- li crea il container dalle variabili MYSQL_DATABASE / MYSQL_USER / MYSQL_PASSWORD.
--
-- Esecuzione manuale (da PowerShell, nella radice del progetto):
--   docker cp docs\init-ikary-db.sql mysql_9:/tmp/init-ikary-db.sql
--   docker exec mysql_9 sh -c 'mysql -uroot -p$MYSQL_ROOT_PASSWORD < /tmp/init-ikary-db.sql'
--
-- Credenziali lette da application.yml tramite il file .env (DB_USER, DB_PASSWORD).
-- =====================================================================

CREATE DATABASE IF NOT EXISTS ikary_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

-- Sostituisci il segnaposto con il valore di DB_PASSWORD del tuo file .env (mai committare la password vera).
CREATE USER IF NOT EXISTS 'ikary'@'%' IDENTIFIED BY 'SOSTITUISCI_CON_DB_PASSWORD';

GRANT ALL PRIVILEGES ON ikary_db.* TO 'ikary'@'%';

-- Verifica
SHOW GRANTS FOR 'ikary'@'%';
