package com.arcadis.otpsmoketests.runner;

import static org.junit.jupiter.api.Assertions.*;

import com.arcadis.otpsmoketests.BaseTestSuite;
import com.arcadis.otpsmoketests.ExecutableTestCase;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CustomTestRunnerTest {

  @Test
  void discoversInheritedAnnotationsAndExplicitCasesAndContinuesAfterAssertionFailure() {
    var suite = new AnnotationSuite();
    var result = CustomTestRunner.runTestSuite(suite, "annotations");
    assertEquals(
      List.of("inherited", "failure", "later", "explicit"),
      suite.executed
    );
    assertEquals(3, result.getTestsSucceededCount());
    assertEquals(1, result.getTestsFailedCount());
    var failure = result.testResults().get(1);
    assertEquals("bFailure", failure.testName());
    assertEquals("Readable failure", failure.displayName());
    assertInstanceOf(AssertionError.class, failure.exception());
    assertEquals("Expected failure", failure.exception().getMessage());
  }

  public static class InheritedSuite extends BaseTestSuite {

    final List<String> executed = new ArrayList<>();

    InheritedSuite() {
      super("annotations", "http://127.0.0.1", ZoneId.of("UTC"));
    }

    @Test
    public void aInherited() {
      executed.add("inherited");
    }
  }

  public static final class AnnotationSuite extends InheritedSuite {

    @Test
    public void cLater() {
      executed.add("later");
    }

    @Test
    @DisplayName("Readable failure")
    public void bFailure() {
      executed.add("failure");
      throw new AssertionError("Expected failure");
    }

    @Override
    public Collection<ExecutableTestCase> testCases() {
      return List.of(
        new ExecutableTestCase(
          "explicit",
          "Explicit case",
          () -> executed.add("explicit")
        )
      );
    }
  }
}
