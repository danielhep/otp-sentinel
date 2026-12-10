package com.arcadis.otpsmoketests.configuration;

import com.arcadis.otpsmoketests.results.ResultSettings;
import dev.kdl.KdlDocument;
import dev.kdl.KdlNode;
import dev.kdl.parse.KdlParseException;
import dev.kdl.parse.KdlParser;
import java.io.IOException;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

public class ConfigurationLoader {

  public static Configuration loadFromFile(String filePath)
    throws IOException, KdlParseException {
    Path path = Path.of(filePath).toAbsolutePath().normalize();
    return load(Files.readString(path), path.getParent());
  }

  public static Configuration loadFromString(String kdlContent)
    throws KdlParseException, IOException {
    return load(kdlContent, Path.of("").toAbsolutePath());
  }

  private static Configuration load(String kdlContent, Path directory)
    throws KdlParseException, IOException {
    KdlParser parser = KdlParser.v2();
    KdlDocument document = parser.parse(kdlContent);
    List<Configuration.DeploymentUnderTest> deployments = new ArrayList<>();

    for (KdlNode node : document.nodes()) {
      if ("deployment".equals(node.name())) {
        deployments.add(parseDeployment(node, directory));
      }
    }

    ResultSettings results = parseResults(document);
    long suiteCount = deployments
      .stream()
      .mapToLong(d -> d.suites().size())
      .sum();
    if (results.maxRuns() < suiteCount) {
      throw new IllegalArgumentException(
        "results max-runs must cover every configured suite (" +
        suiteCount +
        ")"
      );
    }
    return new Configuration(deployments, results);
  }

  private static ResultSettings parseResults(KdlDocument document) {
    var nodes = document
      .nodes()
      .stream()
      .filter(node -> "results".equals(node.name()))
      .toList();
    if (nodes.size() > 1) {
      throw new IllegalArgumentException("Only one results node is allowed");
    }
    return nodes
      .stream()
      .findFirst()
      .map(ConfigurationLoader::parseResultSettings)
      .orElseGet(ResultSettings::defaults);
  }

  private static ResultSettings parseResultSettings(KdlNode node) {
    var defaults = ResultSettings.defaults();
    return new ResultSettings(
      Duration.ofDays(
        readPositiveInteger(
          node,
          "retention-days",
          defaults.retention().toDays(),
          36_500
        )
      ),
      (int) readPositiveInteger(
        node,
        "max-runs",
        defaults.maxRuns(),
        Integer.MAX_VALUE
      )
    );
  }

  private static long readPositiveInteger(
    KdlNode node,
    String property,
    long defaultValue,
    long maximum
  ) {
    return node
      .getProperty(property)
      .map(value -> {
        if (
          !(value.value() instanceof BigInteger number) ||
          number.signum() <= 0 ||
          number.compareTo(BigInteger.valueOf(maximum)) > 0
        ) {
          throw new IllegalArgumentException(
            "results " +
            property +
            " must be an integer between 1 and " +
            maximum
          );
        }
        return number.longValueExact();
      })
      .orElse(defaultValue);
  }

  private static Configuration.DeploymentUnderTest parseDeployment(
    KdlNode deploymentNode,
    Path directory
  ) {
    String name = deploymentNode.getProperty("name").get().value().toString();
    String url = deploymentNode.getProperty("url").get().value().toString();
    ZoneId timeZone = deploymentNode
      .getProperty("timezone")
      .map(value -> ZoneId.of(value.value().toString()))
      .orElse(null);

    List<Configuration.TestSuite> suites = new ArrayList<>();

    for (KdlNode childNode : deploymentNode.children()) {
      if ("test-suite".equals(childNode.name())) {
        suites.add(parseTestSuite(childNode, directory));
      }
    }

    return new Configuration.DeploymentUnderTest(name, url, timeZone, suites);
  }

  private static Configuration.TestSuite parseTestSuite(
    KdlNode testSuiteNode,
    Path directory
  ) {
    String name = testSuiteNode.getProperty("name").get().value().toString();
    String interval = testSuiteNode
      .getProperty("interval")
      .get()
      .value()
      .toString();

    Configuration.SuiteSource source = parseSuiteSource(
      testSuiteNode,
      directory
    );

    String id = testSuiteNode
      .getProperty("id")
      .map(value -> value.value().toString())
      .orElse(null);
    if (id != null && !id.matches("[A-Za-z0-9][A-Za-z0-9._-]*")) {
      throw new IllegalArgumentException(
        "Suite id must contain only letters, digits, periods, underscores or hyphens"
      );
    }
    return new Configuration.TestSuite(name, source, interval, id);
  }

  private static Configuration.SuiteSource parseSuiteSource(
    KdlNode node,
    Path directory
  ) {
    List<Configuration.SuiteSource> sources = new ArrayList<>();
    node
      .getProperty("class")
      .ifPresent(value ->
        sources.add(
          new Configuration.JavaSuite(
            nonBlank(value.value().toString(), "class")
          )
        )
      );
    node
      .getProperty("json")
      .ifPresent(value ->
        sources.add(
          new Configuration.JsonFile(
            directory
              .resolve(nonBlank(value.value().toString(), "json"))
              .normalize()
          )
        )
      );
    node
      .getProperty("json-resource")
      .ifPresent(value ->
        sources.add(
          new Configuration.JsonResource(
            nonBlank(value.value().toString(), "json-resource")
          )
        )
      );
    if (sources.size() != 1) {
      throw new IllegalArgumentException(
        "Each test-suite requires exactly one of class, json, or json-resource"
      );
    }
    return sources.getFirst();
  }

  private static String nonBlank(String value, String property) {
    if (value.isBlank()) throw new IllegalArgumentException(
      property + " must not be blank"
    );
    return value;
  }
}
