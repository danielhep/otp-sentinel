package com.arcadis.otpsmoketests.runner;

import static org.junit.jupiter.api.Assertions.*;

import com.arcadis.otpsmoketests.configuration.ConfigurationLoader;
import com.arcadis.otpsmoketests.tests.PugetSoundRailTestSuite;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class SuiteFactoryTest {

  @Test
  void shortJavaNameResolvesAndRetainsSuiteIdentity() throws Exception {
    var config = ConfigurationLoader.loadFromString(
      """
      deployment name="Example" url="http://127.0.0.1" {
        test-suite name="Rail" class="PugetSoundRail" interval="*/10 * * * *"
      }
      """
    );
    var first = SuiteFactory.create(config).getFirst();
    assertEquals("75226c9f-95c1-3d5b-ba4a-1025aba719ba", first.suite().id());
    assertEquals("Example_Rail", first.suite().metricSuffix());
    assertEquals("*/10 * * * *", first.suite().interval());
    assertInstanceOf(PugetSoundRailTestSuite.class, first.instance());
  }

  @ParameterizedTest
  @MethodSource("invalidSources")
  void invalidSourcesFailDuringStartupBeforeExecution(
    String source,
    String timezone,
    String message
  ) throws Exception {
    var failure = assertThrows(
      IllegalArgumentException.class,
      () -> {
        var config = ConfigurationLoader.loadFromString(
          """
        deployment name="Example" url="http://127.0.0.1" %s {
          test-suite name="Journeys" %s interval="*/10 * * * *"
        }
        """.formatted(
              timezone,
              source
            )
        );
        SuiteFactory.create(config);
      }
    );
    assertTrue(failure.getMessage().contains(message), failure.getMessage());
  }

  static Stream<Arguments> invalidSources() {
    return Stream.of(
      Arguments.of("", "", "exactly one"),
      Arguments.of(
        "class=\"PugetSoundRail\" json=\"journeys.json\"",
        "",
        "exactly one"
      ),
      Arguments.of(
        "json=\"journeys.json\" json-resource=\"journeys.json\"",
        "",
        "exactly one"
      ),
      Arguments.of("class=\"java.lang.String\"", "", "Unknown Java test suite"),
      Arguments.of("class=\"UnknownSuite\"", "", "Unknown Java test suite"),
      Arguments.of(
        "class=\"PugetSoundRailTestSuite\"",
        "",
        "Unknown Java test suite: PugetSoundRailTestSuite"
      ),
      Arguments.of(
        "class=\"com.arcadis.otpsmoketests.tests.PugetSoundRailTestSuite\"",
        "",
        "Unknown Java test suite: com.arcadis.otpsmoketests.tests.PugetSoundRailTestSuite"
      ),
      Arguments.of(
        "class=\"MetroTransitMinneapolis\"",
        "timezone=\"America/Chicago\"",
        "Unknown Java test suite: MetroTransitMinneapolis"
      ),
      Arguments.of(
        "json-resource=\"test-suites/extensions.json\"",
        "",
        "requires a deployment timezone"
      ),
      Arguments.of(
        "json-resource=\"missing.json\"",
        "timezone=\"UTC\"",
        "resource not found"
      ),
      Arguments.of(
        "json-resource=\"test-suites/duplicate-id.json\"",
        "timezone=\"UTC\"",
        "duplicate test ID"
      ),
      Arguments.of("json=\"\"", "timezone=\"UTC\"", "must not be blank")
    );
  }
}
