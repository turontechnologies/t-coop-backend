package com.turontechnologies.tcoop.config;

import com.turontechnologies.tcoop.cooperative.CoopIdentityRules;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;
import org.springframework.stereotype.Component;

/**
 * Gives every co-op that has no short code one made from its name, so each has a readable login
 * link (e.g. /c/sams-co-operative). Runs once; codes can be changed afterwards. Written in Java
 * because the name-to-code rules live in {@link CoopIdentityRules}.
 */
@Component
public class V68__Fill_coop_short_codes extends BaseJavaMigration {

  @Override
  public void migrate(Context context) throws Exception {
    Connection connection = context.getConnection();
    Set<String> taken = new HashSet<>();
    Map<String, String> missing = new LinkedHashMap<>();
    try (Statement statement = connection.createStatement()) {
      // The table has a filtered index, which SQL Server only updates with this on.
      statement.execute("SET QUOTED_IDENTIFIER ON");
      try (ResultSet rows = statement.executeQuery("SELECT id, name, short_code FROM cooperatives ORDER BY created_at, id")) {
        while (rows.next()) {
          String id = rows.getString(1);
          String code = rows.getString(3);
          taken.add(id.toLowerCase(Locale.ROOT));
          if (code == null || code.isBlank()) missing.put(id, rows.getString(2));
          else taken.add(code.toLowerCase(Locale.ROOT));
        }
      }
    }
    try (PreparedStatement update =
        connection.prepareStatement("UPDATE cooperatives SET short_code = ? WHERE id = ?")) {
      for (Map.Entry<String, String> coop : missing.entrySet()) {
        String base = CoopIdentityRules.suggest(coop.getValue());
        String code = base;
        // A co-op whose own ID already matches the code is fine: both lead to the same co-op.
        for (int number = 2;
            taken.contains(code) && !code.equalsIgnoreCase(coop.getKey());
            number++) {
          code = CoopIdentityRules.withNumber(base, number);
        }
        taken.add(code);
        update.setString(1, code);
        update.setString(2, coop.getKey());
        update.executeUpdate();
      }
    }
  }
}
