package com.turontechnologies.tcoop.profile;

/** The password someone chooses to replace the one they were given. */
final class FirstPasswordRules {

  private FirstPasswordRules() {}

  static String problem(String password) {
    if (password.length() < 8) return "Use at least 8 characters";
    if (password.length() > 100) return "Keep it under 100 characters";
    if (password.contains(" ")) return "The password can't have spaces in it";
    if (!password.matches(".*[A-Za-z].*") || !password.matches(".*\\d.*")) {
      return "Use at least one letter and one number";
    }
    return "admin123".equalsIgnoreCase(password) || "password1".equalsIgnoreCase(password)
        ? "That password is too easy to guess. Please choose another."
        : null;
  }
}