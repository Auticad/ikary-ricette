package com.ikary.multidb.config;

import jakarta.persistence.EntityManagerFactory;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * Database PRINCIPALE (ikary_db, Docker, porta 3310).
 * Tutti i bean sono @Primary: e' il database usato quando non si specifica nulla.
 */
@Configuration(proxyBeanMethods = false)
@EnableJpaRepositories(
        basePackages = "com.ikary.multidb.primary.repository",
        entityManagerFactoryRef = "primaryEntityManagerFactory",
        transactionManagerRef = "primaryTransactionManager")
public class PrimaryDataSourceConfig {

    /** Entity dell'esercizio (condivise con la riserva) + entity di esempio del solo primario. */
    private static final String[] ENTITY_PACKAGES = {
            "com.ikary.multidb.entity", "com.ikary.multidb.primary.entity"};

    @Bean
    @Primary
    public DataSource primaryDataSource(DataSourcesProperties properties) {
        return JpaSupport.createDataSource(properties.getPrimary(), "DB_PASSWORD");
    }

    @Bean
    @Primary
    public LocalContainerEntityManagerFactoryBean primaryEntityManagerFactory(
            @Qualifier("primaryDataSource") DataSource dataSource,
            @Value("${app.jpa.primary.ddl-auto:none}") String ddlAuto,
            @Value("${spring.jpa.show-sql:false}") boolean showSql) {
        return JpaSupport.createEntityManagerFactory(dataSource, "primary", ENTITY_PACKAGES, ddlAuto, showSql);
    }

    @Bean
    @Primary
    public PlatformTransactionManager primaryTransactionManager(
            @Qualifier("primaryEntityManagerFactory") EntityManagerFactory entityManagerFactory) {
        return new JpaTransactionManager(entityManagerFactory);
    }
}
