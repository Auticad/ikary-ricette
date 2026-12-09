package com.ikary.multidb;

import com.ikary.multidb.config.DataSourcesProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(DataSourcesProperties.class)
public class IkaryMultiDbApplication {

    public static void main(String[] args) {
        SpringApplication.run(IkaryMultiDbApplication.class, args);
    }
}
