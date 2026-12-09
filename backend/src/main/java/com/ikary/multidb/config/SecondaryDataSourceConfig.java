package com.ikary.multidb.config;

import jakarta.persistence.EntityManagerFactory;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * Database SECONDARIO (altro_db, porta 3306): copia di RISERVA in sola lettura dell'esercizio.
 * Nessun bean e' @Primary: va sempre richiamato per nome (@Qualifier / transactionManager = "...").
 */
@Configuration(proxyBeanMethods = false)
@EnableJpaRepositories(
        basePackages = "com.ikary.multidb.secondary.repository",
        entityManagerFactoryRef = "secondaryEntityManagerFactory",
        transactionManagerRef = "secondaryTransactionManager")
public class SecondaryDataSourceConfig {

    /**
     * Le stesse entity dell'esercizio mappate anche qui: sul secondario stanno le tabelle
     * della copia di riserva (sola lettura) + l'entity di esempio del solo secondario.
     */
    private static final String[] ENTITY_PACKAGES = {
            "com.ikary.multidb.entity", "com.ikary.multidb.secondary.entity"};

    @Bean
    public DataSource secondaryDataSource(DataSourcesProperties properties) {
        return JpaSupport.createDataSource(properties.getSecondary(), "DB2_PASSWORD");
    }

    @Bean
    public LocalContainerEntityManagerFactoryBean secondaryEntityManagerFactory(
            @Qualifier("secondaryDataSource") DataSource dataSource,
            @Value("${app.jpa.secondary.ddl-auto:none}") String ddlAuto,
            @Value("${spring.jpa.show-sql:false}") boolean showSql) {
        return JpaSupport.createEntityManagerFactory(dataSource, "secondary", ENTITY_PACKAGES, ddlAuto, showSql);
    }

    @Bean
    public PlatformTransactionManager secondaryTransactionManager(
            @Qualifier("secondaryEntityManagerFactory") EntityManagerFactory entityManagerFactory) {
        return new JpaTransactionManager(entityManagerFactory);
    }
}
