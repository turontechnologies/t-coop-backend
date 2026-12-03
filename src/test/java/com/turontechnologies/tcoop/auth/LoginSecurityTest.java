package com.turontechnologies.tcoop.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LoginSecurityTest {

  private final JwtService jwt = new JwtService("a-test-secret-that-is-at-least-32-characters", 60);

  @Test
  void aPassNeverWorksAsASessionOrForAnotherPurpose() {
    String pass = jwt.generatePass("MB-0001", LoginService.SETUP_PASS, 2);
    assertTrue(jwt.parseSession(pass).isEmpty());
    assertTrue(jwt.parsePass(pass, DeviceLoginController.APPROVAL_PASS).isEmpty());
    assertEquals("MB-0001", jwt.parsePass(pass, LoginService.SETUP_PASS).orElseThrow());
    assertTrue(jwt.parsePass(null, LoginService.SETUP_PASS).isEmpty());
  }

  @Test
  void easyPinsAreRefused() {
    for (String bad : new String[] {"111111", "123456", "654321", "12345", "12345a", null}) {
      assertNotNull(PinRules.problem(bad), bad);
    }
    assertNull(PinRules.problem("482915"));
  }

  @Test
  void deviceKeysMatchOnlyThemselves() {
    String key = DeviceSecrets.create();
    assertTrue(DeviceSecrets.matches(key, DeviceSecrets.hash(key)));
    assertFalse(DeviceSecrets.matches(DeviceSecrets.create(), DeviceSecrets.hash(key)));
    assertFalse(DeviceSecrets.matches(null, DeviceSecrets.hash(key)));
    assertFalse(DeviceSecrets.matches(key, null));
  }

  @Test
  void emailIsMostlyHidden() {
    assertEquals("a***@gmail.com", LoginService.maskEmail("ada@gmail.com"));
  }
}
