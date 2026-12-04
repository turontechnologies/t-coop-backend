package com.turontechnologies.tcoop.cooperative;

import org.springframework.stereotype.Component;

/** Whether a short code is free, and a free one made from a co-op's name. */
@Component
public class CoopShortCodes {

  private final CooperativeRepository cooperativeRepository;

  public CoopShortCodes(CooperativeRepository cooperativeRepository) {
    this.cooperativeRepository = cooperativeRepository;
  }

  /**
   * Another co-op's short code or ID counts as taken: either one finds a co-op from a link, so
   * they must never clash. {@code ownId} may be null for a co-op that doesn't exist yet.
   */
  public boolean isTaken(String code, String ownId) {
    return cooperativeRepository
            .findFirstByShortCodeIgnoreCase(code)
            .filter(other -> !other.getId().equalsIgnoreCase(String.valueOf(ownId)))
            .isPresent()
        || cooperativeRepository
            .findFirstByIdIgnoreCase(code)
            .filter(other -> !other.getId().equalsIgnoreCase(String.valueOf(ownId)))
            .isPresent();
  }

  /** The code made from the name, or the same with -2, -3 and so on when it's taken. */
  public String firstFree(String name, String ownId) {
    String base = CoopIdentityRules.suggest(name);
    if (!isTaken(base, ownId)) return base;
    for (int number = 2; ; number++) {
      String code = CoopIdentityRules.withNumber(base, number);
      if (!isTaken(code, ownId)) return code;
    }
  }
}
