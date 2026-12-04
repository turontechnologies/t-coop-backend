package com.turontechnologies.tcoop.cooperative;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class CoopIdentityRulesTest {

  @Test
  void suggestsAValidCodeFromTheName() {
    assertEquals("sams-co-operative", CoopIdentityRules.suggest("Sam's co-operative"));
    assertEquals("uniterise", CoopIdentityRules.suggest("UNITERISE"));
    assertEquals("a-b", CoopIdentityRules.suggest("A.B."));
    assertEquals("ab-coop", CoopIdentityRules.suggest("AB"));
    assertEquals("coop", CoopIdentityRules.suggest("!!!"));
    assertEquals("admin-coop", CoopIdentityRules.suggest("Admin"));
    String longName = CoopIdentityRules.suggest("The Very Long Name Farmers Multipurpose Society Limited");
    assertNull(CoopIdentityRules.codeProblem(longName), longName);
    String numbered = CoopIdentityRules.withNumber(longName, 12);
    assertNull(CoopIdentityRules.codeProblem(numbered), numbered);
    assertEquals("sams-coop-2", CoopIdentityRules.withNumber("sams-coop", 2));
  }

  @Test
  void cleansWhatWasTyped() {
    assertEquals("unity-coop", CoopIdentityRules.clean("  Unity-Coop "));
    assertNull(CoopIdentityRules.clean("  "));
  }

  @Test
  void acceptsSimpleCodesAndRejectsTheRest() {
    for (String good : new String[] {"abc", "unity", "unity-coop", "coop2"}) {
      assertNull(CoopIdentityRules.codeProblem(good), good);
    }
    for (String bad : new String[] {"ab", "-unity", "unity-", "unity--coop", "unity coop", "a/b", "admin", "a".repeat(31)}) {
      assertNotNull(CoopIdentityRules.codeProblem(bad), bad);
    }
  }

  @Test
  void colourMustBeReadableUnderWhiteText() {
    assertNull(CoopIdentityRules.colorProblem("#00543d"));
    assertNull(CoopIdentityRules.colorProblem(null));
    assertNotNull(CoopIdentityRules.colorProblem("#ffff00"));
    assertNotNull(CoopIdentityRules.colorProblem("red"));
  }
}