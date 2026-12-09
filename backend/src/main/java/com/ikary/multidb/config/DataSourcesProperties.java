package com.ikary.multidb.config;

import com.zaxxer.hikari.HikariConfig;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Lega le sezioni spring.datasource.primary e spring.datasource.secondary dell'application.yml.
 *
 * Il blocco "hikari" viene legato direttamente a un HikariConfig: pool-name,
 * maximum-pool-size e ogni altra proprieta' Hikari (minimum-idle, connection-timeout...)
 * funzionano con la sintassi relaxed di Spring Boot.
 *
 * Perche' non usare direttamente HikariDataSource come bean con @ConfigurationProperties?
 * Perche' HikariDataSource non ha una proprieta' "hikari": le chiavi annidate
 * (pool-name, maximum-pool-size) verrebbero ignorate in silenzio.
 */
@ConfigurationProperties(prefix = "spring.datasource")
public class DataSourcesProperties {

    private final DbProperties primary = new DbProperties();
    private final DbProperties secondary = new DbProperties();

    public DbProperties getPrimary() {
        return primary;
    }

    public DbProperties getSecondary() {
        return secondary;
    }

    public static class DbProperties {

        private String jdbcUrl;
        private String username;
        private String password;
        private String driverClassName;
        private final HikariConfig hikari = new HikariConfig();

        public String getJdbcUrl() {
            return jdbcUrl;
        }

        public void setJdbcUrl(String jdbcUrl) {
            this.jdbcUrl = jdbcUrl;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }

        public String getDriverClassName() {
            return driverClassName;
        }

        public void setDriverClassName(String driverClassName) {
            this.driverClassName = driverClassName;
        }

        public HikariConfig getHikari() {
            return hikari;
        }
    }
}
