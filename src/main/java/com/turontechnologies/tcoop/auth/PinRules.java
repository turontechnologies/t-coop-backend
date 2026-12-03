package com.turontechnologies.tcoop.auth;

/** A login PIN: six digits that aren't one of the first things anyone would guess. */
final class PinRules {

  private PinRules() {}

  /** What's wrong with the PIN, or null when it's fine. */
  static String problem(String pin) {
    if (pin == null || !pin.matches("[0-9]{6}")) return "The PIN must be 6 digits";
    boolean same = pin.chars().distinct().count() == 1;
    boolean inOrder = "01234567890".contains(pin) || "09876543210".contains(pin);
    return same || inOrder ? "That PIN is too easy to guess. Please choose another." : null;
  }
}
