package com.turontechnologies.tcoop.config;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import org.flywaydb.core.api.FlywayException;
import org.flywaydb.core.api.MigrationVersion;
import org.flywaydb.core.api.callback.Callback;
import org.flywaydb.core.api.callback.Context;
import org.flywaydb.core.api.callback.Event;
import org.springframework.stereotype.Component;

/**
 * Lets a brand-new database get past V20. V1 made an early version of the notices tables that the
 * app never used, and V20 makes the real ones under the same names. Neither file can be edited:
 * databases that already ran them would refuse to start over the changed checksum. So the early
 * tables are removed here, just before V20 runs and at no other time.
 */
@Component
public class NoticesMigrationFix implements Callback {

  private static final MigrationVersion NOTICES = MigrationVersion.fromVersion("20");

  /** Only V1 made this one, so it marks the early version. */
  private static final String EARLY_ONLY = "notice_target_cooperatives";

  /** Tables that point at notices come first. */
  private static final List<String> EARLY_TABLES =
      List.of("notice_read_receipts", "notice_replies", EARLY_ONLY, "notices");

  @Override
  public boolean supports(Event event, Context context) {
    return event == Event.BEFORE_EACH_MIGRATE;
  }

  @Override
  public boolean canHandleInTransaction(Event event, Context context) {
    return true;
  }

  @Override
  public void handle(Event event, Context context) {
    if (context.getMigrationInfo() == null
        || !NOTICES.equals(context.getMigrationInfo().getVersion())) {
      return;
    }
    // Flyway's own connection, so it isn't ours to close.
    Connection connection = context.getConnection();
    try (Statement statement = connection.createStatement()) {
      if (!exists(statement, EARLY_ONLY)) return;
      for (String table : EARLY_TABLES) {
        if (exists(statement, table) && number(statement, "SELECT COUNT(*) FROM " + table) > 0) {
          throw new FlywayException(
              "The early table '" + table + "' has data in it, so V20 can't replace it. Nothing was"
                  + " removed. Save that data elsewhere and empty the table, then start again.");
        }
      }
      for (String table : EARLY_TABLES) {
        statement.execute("DROP TABLE IF EXISTS " + table);
      }
    } catch (SQLException e) {
      throw new FlywayException("Couldn't remove the early notices tables before V20", e);
    }
  }

  @Override
  public String getCallbackName() {
    return "notices-migration-fix";
  }

  private static boolean exists(Statement statement, String table) throws SQLException {
    return number(statement, "SELECT COUNT(*) FROM sys.tables WHERE name = '" + table + "'") > 0;
  }

  private static long number(Statement statement, String sql) throws SQLException {
    try (ResultSet result = statement.executeQuery(sql)) {
      result.next();
      return result.getLong(1);
    }
  }
}
