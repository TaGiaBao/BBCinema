package com.bbcinema.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Locale;

@Slf4j
@Component
@Order(0)
@Profile("!prod")
@ConditionalOnProperty(name = "spring.flyway.enabled", havingValue = "false", matchIfMissing = true)
public class DayTypeColumnUpgrade implements ApplicationRunner {

    static final String VALUES = "'HOLIDAY','WEEKDAY','WEEKEND'";
    static final String MYSQL_SYNTAX = "ALTER TABLE ticket_prices MODIFY COLUMN day_type ENUM(" + VALUES + ") NOT NULL";
    static final String H2_SYNTAX = "ALTER TABLE ticket_prices ALTER COLUMN day_type ENUM(" + VALUES + ") NOT NULL";

    private final DataSource dataSource;

    public DayTypeColumnUpgrade(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) {
        upgrade();
    }

    boolean upgrade() {
        try (Connection connection = dataSource.getConnection()) {
            if (!needsHoliday(connection)) {
                return false;
            }
            try (Statement statement = connection.createStatement()) {
                try {
                    statement.execute(MYSQL_SYNTAX);
                } catch (SQLException mysqlSyntaxRefused) {
                    statement.execute(H2_SYNTAX);
                }
            }
            if (!connection.getAutoCommit()) {
                connection.commit();
            }
            log.info("ticket_prices.day_type now accepts HOLIDAY (database created before holiday prices)");
            return true;
        } catch (SQLException | RuntimeException e) {
            log.warn("Could not add HOLIDAY to ticket_prices.day_type, saving holiday prices may fail: {}", e.getMessage());
            return false;
        }
    }

    private static boolean needsHoliday(Connection connection) throws SQLException {
        DatabaseMetaData meta = connection.getMetaData();
        String typeName = null;
        for (String[] names : new String[][]{{"ticket_prices", "day_type"}, {"TICKET_PRICES", "DAY_TYPE"}}) {
            try (ResultSet rs = meta.getColumns(connection.getCatalog(), null, names[0], names[1])) {
                if (rs.next()) {
                    typeName = rs.getString("TYPE_NAME");
                    break;
                }
            }
        }
        if (typeName == null || !typeName.toUpperCase(Locale.ROOT).startsWith("ENUM")) {
            return false;
        }
        return !acceptsHoliday(connection);
    }

    private static boolean acceptsHoliday(Connection connection) {
        String[] queries = {
                "SELECT column_type FROM information_schema.columns WHERE table_schema = DATABASE()"
                        + " AND table_name = 'ticket_prices' AND column_name = 'day_type'",
                "SELECT value_name FROM information_schema.enum_values WHERE LOWER(object_name) = 'ticket_prices'"
                        + " AND LOWER(enum_identifier) IN (SELECT LOWER(dtd_identifier) FROM information_schema.columns"
                        + " WHERE LOWER(table_name) = 'ticket_prices' AND LOWER(column_name) = 'day_type')"
        };
        for (String query : queries) {
            try (Statement statement = connection.createStatement(); ResultSet rs = statement.executeQuery(query)) {
                boolean any = false;
                while (rs.next()) {
                    any = true;
                    String value = rs.getString(1);
                    if (value != null && value.toUpperCase(Locale.ROOT).contains("HOLIDAY")) {
                        return true;
                    }
                }
                if (any) {
                    return false;
                }
            } catch (SQLException notThisDatabase) {
            }
        }
        return false;
    }
}
