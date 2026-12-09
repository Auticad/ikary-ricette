package com.ikary.multidb.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.util.HashMap;
import java.util.Map;
import javax.sql.DataSource;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.util.StringUtils;

/**
 * Codice comune alle due configurazioni, per non duplicarlo.
 */
final class JpaSupport {

    private JpaSupport() {
    }

    static HikariDataSource createDataSource(DataSourcesProperties.DbProperties props, String passwordVariable) {
        HikariConfig config = props.getHikari();
        config.setJdbcUrl(props.getJdbcUrl());
        config.setUsername(props.getUsername());
        // Nessuna password predefinita nel codice: se manca, l'avvio si ferma con un messaggio chiaro.
        config.setPassword(RequiredSecret.require(props.getPassword(), passwordVariable));
        if (StringUtils.hasText(props.getDriverClassName())) {
            config.setDriverClassName(props.getDriverClassName());
        }
        // Il pool apre la connessione subito: se il database non risponde l'avvio fallisce (fail-fast).
        return new HikariDataSource(config);
    }

    static LocalContainerEntityManagerFactoryBean createEntityManagerFactory(
            DataSource dataSource, String persistenceUnit, String[] entityPackages,
            String ddlAuto, boolean showSql) {

        Map<String, Object> jpa = new HashMap<>();
        jpa.put("hibernate.hbm2ddl.auto", ddlAuto);
        jpa.put("hibernate.show_sql", showSql);
        // Replica il comportamento di default di Spring Boot: camelCase -> snake_case.
        jpa.put("hibernate.physical_naming_strategy",
                "org.hibernate.boot.model.naming.CamelCaseToUnderscoresNamingStrategy");

        LocalContainerEntityManagerFactoryBean emf = new LocalContainerEntityManagerFactoryBean();
        emf.setDataSource(dataSource);
        emf.setPersistenceUnitName(persistenceUnit);
        emf.setPackagesToScan(entityPackages);
        emf.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
        emf.setJpaPropertyMap(jpa);
        return emf;
    }
}
