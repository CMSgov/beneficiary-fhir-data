package gov.cms.bfd.server.ng;

import gov.cms.bfd.server.ng.audit.AuditEventRepository;
import gov.cms.bfd.server.ng.config.CertPartnersConfiguration;
import gov.cms.bfd.server.ng.config.Configuration;
import gov.cms.bfd.server.ng.log.AuditLogger;
import gov.cms.bfd.server.ng.log.DynamoDbAuditLogger;
import gov.cms.bfd.server.ng.log.LogStreamAuditLogger;
import gov.cms.bfd.server.ng.testUtil.TransientJdbcExceptionDataSource;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.nio.file.Paths;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import javax.sql.DataSource;
import lombok.extern.slf4j.Slf4j;
import org.flywaydb.core.Flyway;
import org.junit.platform.commons.util.StringUtils;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.ClassPathResource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@TestConfiguration
public class IntegrationTestConfiguration {
  @Value("${project.basedir}")
  private String baseDir;

  @Bean
  @Primary
  public Clock testClock() {
    return Clock.fixed(Instant.parse("2025-01-02T00:00:00Z"), ZoneId.of("UTC"));
  }

  private static PostgreSQLContainer postgresContainer;
  private static GenericContainer<?> dynamoDbContainer;

  @Bean
  @ServiceConnection
  public PostgreSQLContainer postgres(Clock clock) throws IOException, InterruptedException {
    synchronized (IntegrationTestConfiguration.class) {
      if (postgresContainer == null) {
        if (StringUtils.isNotBlank(System.getenv("PGPASSWORD"))
            || StringUtils.isNotBlank(System.getenv("BFD_SENSITIVE_DB_PASSWORD"))) {
          // Postgres environment variables can interfere with the database configuration and should
          // not be used here.
          throw new RuntimeException("Database variables should not be set while running tests");
        }
        // Provides an implementation of JdbcConnectionDetails that will be injected into the Spring
        // context
        var databaseImage = System.getProperty("its.testcontainer.db.image", "postgres:16");

        var container =
            new PostgreSQLContainer(
                    DockerImageName.parse(databaseImage).asCompatibleSubstituteFor("postgres"))
                .withDatabaseName("testdb")
                .withUsername("bfdtest")
                .withPassword("bfdtest")
                .waitingFor(Wait.forListeningPort())
                .withInitScript(new ClassPathResource("mock-idr.sql").getPath());
        container.start();
        runMigrator(container);

        var date = clock.instant().truncatedTo(ChronoUnit.DAYS);

        runPython(
            container,
            date,
            "uv",
            "run",
            "idr-pipeline",
            "--source",
            "postgres",
            "--load-mode",
            "synthetic",
            "--load-type",
            "initial",
            "--seed-from",
            "./test_samples2");
        postgresContainer = container;
      }
    }
    return postgresContainer;
  }

  private void runMigrator(PostgreSQLContainer container) {
    var flyway =
        Flyway.configure()
            .configuration(
                Map.of(
                    "flyway.schemas",
                    "idr",
                    "flyway.url",
                    container.getJdbcUrl(),
                    "flyway.user",
                    container.getUsername(),
                    "flyway.password",
                    container.getPassword(),
                    "flyway.locations",
                    "filesystem:" + Paths.get(baseDir, "../bfd-db-migrator-ng/migrations")))
            .load();
    var result = flyway.migrate();
    if (!result.success) {
      throw new RuntimeException(result.exceptionObject);
    }
  }

  private void runPython(PostgreSQLContainer container, Instant date, String... args)
      throws IOException, InterruptedException {
    ProcessBuilder processBuilder = new ProcessBuilder(args);
    var env = processBuilder.environment();
    env.put("BFD_DB_ENDPOINT", container.getHost());
    env.put("BFD_DB_PORT", container.getMappedPort(5432).toString());
    env.put("BFD_DB_USERNAME", container.getUsername());
    env.put("BFD_DB_PASSWORD", container.getPassword());
    env.put("BFD_DB_NAME", container.getDatabaseName());
    // Partitions are necessary for massive amounts of prod data, but will cause our modestly-sized
    // test data to load significantly slower.
    env.put("IDR_ENABLE_PARTITIONS", "0");
    env.put("BFD_TEST_DATE", date.toString());
    env.put("IDR_PER_BATCH_MIN_CONNECTIONS", "1");
    env.put("IDR_PER_BATCH_MAX_CONNECTIONS", "1");
    // Suppress noisy output unless the log level is explicitly set
    env.putIfAbsent("IDR_LOG_LEVEL", "WARNING");

    processBuilder
        .directory(new File(Paths.get(baseDir, "../bfd-pipeline-idr").toString()))
        .redirectErrorStream(true);
    var process = processBuilder.start();
    var pipelineLogger = startLogger(process);
    pipelineLogger.join();
    var code = process.waitFor();
    if (code > 0) {
      throw new RuntimeException("Command failed. See logs for details.");
    }
  }

  private static Thread startLogger(Process process) {
    var inputStream = process.getInputStream();
    // Run logger in a separate thread to prevent excessive logs from filling up the internal buffer
    // and causing the process to hang
    var consumer =
        new Thread(
            () -> {
              try (var reader = new BufferedReader(new InputStreamReader(inputStream))) {
                String line;
                while ((line = reader.readLine()) != null) {
                  if (line.contains("| ERROR")) {
                    log.error(line);
                  } else if (line.contains("| WARN")) {
                    log.warn(line);
                  } else {
                    log.info(line);
                  }
                }
              } catch (IOException e) {
                log.error("Error reading process output", e);
              }
            });
    consumer.start();
    return consumer;
  }

  @Bean
  @SuppressWarnings("resource")
  public GenericContainer<?> dynamoDbContainer() {
    synchronized (IntegrationTestConfiguration.class) {
      if (dynamoDbContainer == null) {
        var container =
            new GenericContainer<>(DockerImageName.parse("amazon/dynamodb-local:3.3.0"))
                .withExposedPorts(8000)
                .waitingFor(Wait.forListeningPort());
        container.start();
        dynamoDbContainer = container;
      }
    }
    return dynamoDbContainer;
  }

  @Bean
  @Primary
  public DynamoDbClient testDynamoDbClient(
      @Qualifier("dynamoDbContainer") GenericContainer<?> dynamoDbContainer) {
    var endpoint =
        String.format(
            "http://%s:%d", dynamoDbContainer.getHost(), dynamoDbContainer.getMappedPort(8000));

    return DynamoDbClient.builder()
        .endpointOverride(URI.create(endpoint))
        .region(Region.US_EAST_1)
        .credentialsProvider(
            StaticCredentialsProvider.create(AwsBasicCredentials.create("dummy", "dummy")))
        .build();
  }

  @Bean
  @Primary
  public AuditLogger testAuditLogger(
      AuditEventRepository repository,
      JsonMapper jsonMapper,
      CertPartnersConfiguration certPartnersConfiguration) {
    var logStreamLogger = new LogStreamAuditLogger(jsonMapper);
    var dynamoLogger =
        new DynamoDbAuditLogger(
            repository, jsonMapper, certPartnersConfiguration.getPartnerNamesByCertificateAlias());

    return auditRecord -> {
      logStreamLogger.log(auditRecord);
      dynamoLogger.log(auditRecord);
    };
  }

  @Bean
  @Primary
  public DataSource testDataSource(Configuration configuration) {
    return new TransientJdbcExceptionDataSource(configuration.createDataSource());
  }
}
