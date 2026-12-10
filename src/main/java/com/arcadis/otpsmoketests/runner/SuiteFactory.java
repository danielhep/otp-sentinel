package com.arcadis.otpsmoketests.runner;

import com.arcadis.otpsmoketests.BaseTestSuite;
import com.arcadis.otpsmoketests.SuiteContext;
import com.arcadis.otpsmoketests.configuration.Configuration;
import com.arcadis.otpsmoketests.results.Results;
import com.arcadis.otpsmoketests.tests.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Constructs configured suites once, independently of configuration parsing and execution. */
public final class SuiteFactory {

  private SuiteFactory() {}

  public static List<ConfiguredSuite> create(Configuration configuration)
    throws IOException {
    List<ConfiguredSuite> suites = new ArrayList<>();
    for (var deployment : configuration.deploymentsUnderTest()) {
      for (var suite : deployment.suites()) {
        suites.add(
          new ConfiguredSuite(
            metadata(deployment, suite),
            create(deployment, suite)
          )
        );
      }
    }
    return List.copyOf(suites);
  }

  private static BaseTestSuite create(
    Configuration.DeploymentUnderTest deployment,
    Configuration.TestSuite suite
  ) throws IOException {
    return switch (suite.source()) {
      case Configuration.JavaSuite java -> createJava(
        java.name(),
        deployment.url(),
        deployment.name()
      );
      case Configuration.JsonFile json -> JsonTestSuite.fromFile(
        json.path(),
        context(deployment, suite)
      );
      case Configuration.JsonResource json -> JsonTestSuite.fromResource(
        json.path(),
        context(deployment, suite)
      );
    };
  }

  private static SuiteContext context(
    Configuration.DeploymentUnderTest deployment,
    Configuration.TestSuite suite
  ) {
    if (deployment.timeZone() == null) {
      throw new IllegalArgumentException(
        "JSON suite '" + suite.name() + "' requires a deployment timezone"
      );
    }
    return new SuiteContext(
      deployment.name() + "." + suite.name(),
      deployment.url(),
      deployment.timeZone()
    );
  }

  private static BaseTestSuite createJava(
    String name,
    String baseUrl,
    String deploymentName
  ) {
    return switch (name) {
      case "PugetSoundFares" -> new PugetSoundFaresTestSuite(
        baseUrl,
        deploymentName
      );
      case "PugetSoundLocalOnDemand" -> new PugetSoundLocalOnDemandTestSuite(
        baseUrl,
        deploymentName
      );
      case "PugetSoundLocalTransit" -> new PugetSoundLocalTransitTestSuite(
        baseUrl,
        deploymentName
      );
      case "PugetSoundRail" -> new PugetSoundRailTestSuite(
        baseUrl,
        deploymentName
      );
      case "PugetSoundSpecializedTransportation" -> new PugetSoundSpecializedTransportationTestSuite(
        baseUrl,
        deploymentName
      );
      case "SoundTransitInventory" -> new SoundTransitInventoryTestSuite(
        baseUrl,
        deploymentName
      );
      default -> throw new IllegalArgumentException(
        "Unknown Java test suite: " + name
      );
    };
  }

  private static Results.Suite metadata(
    Configuration.DeploymentUnderTest deployment,
    Configuration.TestSuite suite
  ) {
    String suffix =
      (deployment.name() + "_" + suite.name()).replaceAll(
          "[^a-zA-Z0-9_:]",
          "_"
        );
    String id = suite.id() == null
      ? UUID
        .nameUUIDFromBytes(
          (
            deployment.name().length() + ":" + deployment.name() + suite.name()
          ).getBytes(StandardCharsets.UTF_8)
        )
        .toString()
      : suite.id();
    return new Results.Suite(
      id,
      deployment.name(),
      suite.name(),
      suffix,
      suite.interval()
    );
  }
}
