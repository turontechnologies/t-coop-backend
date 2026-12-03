package com.turontechnologies.tcoop.config;

import java.sql.SQLException;
import java.sql.Statement;
import org.flywaydb.core.api.FlywayException;
import org.flywaydb.core.api.MigrationVersion;
import org.flywaydb.core.api.callback.Callback;
import org.flywaydb.core.api.callback.Context;
import org.flywaydb.core.api.callback.Event;
import org.springframework.stereotype.Component;

/**
 * V2 adds three demo accounts whose password is written in the code. On a brand-new database they
 * are locked straight after V2, so nobody can log in to them. It runs only when V2 itself runs,
 * so databases that already exist are never touched. The first real super admin comes from
 * FIRST_ADMIN_* settings instead (see FirstSuperAdmin).
 */
@Component
public class DemoAccountsLock implements Callback {

  private static final MigrationVersion DEMO_SEED = MigrationVersion.fromVersion("2");

  /** Not a BCrypt hash, so no password can ever match it. */
  static final String LOCKED = "locked:demo-account";

  @Override
  public boolean supports(Event event, Context context) {
    return event == Event.AFTER_EACH_MIGRATE;
  }

  @Override
  public boolean canHandleInTransaction(Event event, Context context) {
    return true;
  }

  @Override
  public void handle(Event event, Context context) {
    if (context.getMigrationInfo() == null
        || !DEMO_SEED.equals(context.getMigrationInfo().getVersion())) {
      return;
    }
    try (Statement statement = context.getConnection().createStatement()) {
      statement.executeUpdate(
          "UPDATE members SET password_hash = '" + LOCKED + "'"
              + " WHERE id IN ('SA-0001', 'AD-0001', 'MB-0001')");
    } catch (SQLException e) {
      throw new FlywayException("Couldn't lock the demo accounts", e);
    }
  }

  @Override
  public String getCallbackName() {
    return "demo-accounts-lock";
  }
}