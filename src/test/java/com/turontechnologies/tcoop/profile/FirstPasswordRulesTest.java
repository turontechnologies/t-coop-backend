package com.turontechnologies.tcoop.profile;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class FirstPasswordRulesTest {

  @Test
  void weakPasswordsAreRefused() {
    for (String bad : new String[] {"abc123", "abcdefgh", "12345678", "has space1", "ADMIN123"}) {
      assertNotNull(FirstPasswordRules.problem(bad), bad);
    }
    assertNull(FirstPasswordRules.problem("Mango2026"));
  }
}
