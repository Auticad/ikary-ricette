package com.ikary.multidb.runner;

import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * All'avvio interroga entrambi i database e scrive nel log database, utente e pool usati.
 * Serve a verificare che il collegamento sia davvero a due database distinti.
 * Si disattiva con app.check-connections=false.
 */
@Component
@ConditionalOnProperty(name = "app.check-connections", havingValue = "true", matchIfMissing = true)
public class ConnectionCheckRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(ConnectionCheckRunner.class);

    private final DataSource primary;
    private final DataSource secondary;

    public ConnectionCheckRunner(@Qualifier("primaryDataSource") DataSource primary,
                                 @Qualifier("secondaryDataSource") DataSource secondary) {
        this.primary = primary;
        this.secondary = secondary;
    }

    @Override
    public void run(String... args) throws Exception {
        check("PRIMARY", primary);
        check("SECONDARY", secondary);
    }

    private void check(String label, DataSource dataSource) throws SQLException {
        String pool = dataSource instanceof HikariDataSource h ? h.getPoolName() : "n/d";
        try (Connection c = dataSource.getConnection();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT DATABASE(), CURRENT_USER(), @@port")) {
            rs.next();
            log.info("[{}] pool={} database={} utente={} porta={}",
                    label, pool, rs.getString(1), rs.getString(2), rs.getInt(3));
        }
    }
}
