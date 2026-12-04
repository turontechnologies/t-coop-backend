package com.turontechnologies.tcoop.cooperative;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/** What a co-op's short code and brand colour may be. */
public final class CoopIdentityRules {

  private static final Pattern CODE = Pattern.compile("^[a-z0-9](?:[a-z0-9]|-(?=[a-z0-9])){2,29}$");
  private static final Pattern COLOR = Pattern.compile("^#[0-9a-f]{6}$");

  /** Words the website or the platform needs for itself, since a code will become a web link. */
  private static final Set<String> RESERVED =
      Set.of("admin", "api", "app", "www", "login", "join", "support", "help", "dashboard", "settings",
          "t-coop", "tcoop", "t-cooperative", "turon", "mail", "static", "reports", "members", "loans", "savings");

  private CoopIdentityRules() {}

  /** Trimmed and lower case; null when empty. */
  public static String clean(String value) {
    return value == null || value.isBlank() ? null : value.trim().toLowerCase(Locale.ROOT);
  }

  /** The problem with a cleaned code, or null when it's fine. */
  public static String codeProblem(String code) {
    if (code == null) return null;
    if (!CODE.matcher(code).matches()) {
      return "Use 3 to 30 letters, numbers or single dashes, starting and ending with a letter or number";
    }
    return RESERVED.contains(code) ? "That short code is kept for the platform. Please choose another." : null;
  }

  /**
   * A short code made from the co-op's name, e.g. "Sam's Co-operative" becomes "sams-co-operative".
   * It always passes {@link #codeProblem}, but may still be taken; see {@link #withNumber}.
   */
  public static String suggest(String name) {
    String code =
        (name == null ? "" : name)
            .toLowerCase(Locale.ROOT)
            .replaceAll("['’`]", "")
            .replaceAll("[^a-z0-9]+", "-")
            .replaceAll("^-+|-+$", "");
    code = trimTo(code, 30);
    if (code.length() < 3) code = code.isEmpty() ? "coop" : code + "-coop";
    if (RESERVED.contains(code)) code = trimTo(code, 25) + "-coop";
    return code;
  }

  /** The code with a number on the end, still 30 characters at most: "sams-coop" and 2 give "sams-coop-2". */
  public static String withNumber(String code, int number) {
    String end = "-" + number;
    return trimTo(code, 30 - end.length()) + end;
  }

  private static String trimTo(String code, int length) {
    String cut = code.length() > length ? code.substring(0, length) : code;
    return cut.replaceAll("-+$", "");
  }

  /** The problem with a cleaned colour, or null when it's fine. White text must be readable on it. */
  public static String colorProblem(String color) {
    if (color == null) return null;
    if (!COLOR.matcher(color).matches()) return "Choose a valid colour";
    return contrastWithWhite(color) < 4.5
        ? "That colour is too light for white writing to show on it. Choose a darker one."
        : null;
  }

  /** The WCAG contrast ratio between white and the colour. */
  static double contrastWithWhite(String color) {
    double luminance =
        0.2126 * channel(color, 1) + 0.7152 * channel(color, 3) + 0.0722 * channel(color, 5);
    return 1.05 / (luminance + 0.05);
  }

  private static double channel(String color, int at) {
    double value = Integer.parseInt(color.substring(at, at + 2), 16) / 255.0;
    return value <= 0.04045 ? value / 12.92 : Math.pow((value + 0.055) / 1.055, 2.4);
  }
}