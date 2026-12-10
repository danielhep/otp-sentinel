package com.arcadis.otpsmoketests;

import java.time.ZoneId;
import java.util.Objects;

/** Deployment settings used by a reusable suite, including suites created at runtime. */
public record SuiteContext(String suiteName, String baseUrl, ZoneId timeZone) {
  public SuiteContext {
    Objects.requireNonNull(suiteName, "suiteName must not be null");
    Objects.requireNonNull(baseUrl, "baseUrl must not be null");
    Objects.requireNonNull(timeZone, "timeZone must not be null");
  }
}
