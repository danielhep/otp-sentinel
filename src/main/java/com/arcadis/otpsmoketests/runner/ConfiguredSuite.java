package com.arcadis.otpsmoketests.runner;

import com.arcadis.otpsmoketests.BaseTestSuite;
import com.arcadis.otpsmoketests.results.Results;
import java.util.Objects;

/** A constructed suite and the identity and schedule used to report its executions. */
public record ConfiguredSuite(Results.Suite suite, BaseTestSuite instance) {
  public ConfiguredSuite {
    Objects.requireNonNull(suite, "suite must not be null");
    Objects.requireNonNull(instance, "instance must not be null");
  }
}
