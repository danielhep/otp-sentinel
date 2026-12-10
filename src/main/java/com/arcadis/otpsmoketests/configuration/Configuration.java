package com.arcadis.otpsmoketests.configuration;

import com.arcadis.otpsmoketests.results.ResultSettings;
import java.nio.file.Path;
import java.time.ZoneId;
import java.util.Collection;

public record Configuration(
  Collection<DeploymentUnderTest> deploymentsUnderTest,
  ResultSettings results
) {
  public record DeploymentUnderTest(
    String name,
    String url,
    ZoneId timeZone,
    Collection<TestSuite> suites
  ) {}

  public record TestSuite(
    String name,
    SuiteSource source,
    String interval,
    String id
  ) {
    public TestSuite(String name, SuiteSource source, String interval) {
      this(name, source, interval, null);
    }
  }

  public sealed interface SuiteSource
    permits JavaSuite, JsonFile, JsonResource {}

  public record JavaSuite(String name) implements SuiteSource {}

  public record JsonFile(Path path) implements SuiteSource {}

  public record JsonResource(String path) implements SuiteSource {}
}
