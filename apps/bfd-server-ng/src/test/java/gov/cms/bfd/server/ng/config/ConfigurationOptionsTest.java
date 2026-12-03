package gov.cms.bfd.server.ng.config;

import static org.junit.jupiter.api.Assertions.*;

import gov.cms.bfd.sharedutils.database.DatabaseOptions;
import gov.cms.bfd.sharedutils.database.SingleNodeHostOverrideConnectionPluginFactory;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import software.amazon.awssdk.auth.credentials.AnonymousCredentialsProvider;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.regions.providers.AwsRegionProvider;
import software.amazon.jdbc.plugin.AuroraConnectionTrackerPluginFactory;
import software.amazon.jdbc.plugin.AuroraInitialConnectionStrategyPluginFactory;
import software.amazon.jdbc.plugin.efm2.HostMonitoringConnectionPluginFactory;
import software.amazon.jdbc.plugin.failover2.FailoverConnectionPluginFactory;

/** Unit tests for binding database configuration properties onto {@link Configuration}. */
public class ConfigurationOptionsTest {

  // Copied from prod SOPS for sanity checking! Being here does not mean SOPS is using this!
  private static final List<String> PROD_PROPERTIES =
      List.of(
          "bfd.sensitive.db.username=user",
          "bfd.sensitive.db.password=pass",
          "bfd.nonsensitive.db.hikari.max_pool_size=80",
          "bfd.nonsensitive.db.hikari.min_idle_connections=20",
          "bfd.nonsensitive.db.hikari.idle_timeout_ms=900000",
          "bfd.nonsensitive.db.hikari.init_fail_timeout_ms=-1",
          "bfd.nonsensitive.db.hikari.connection_timeout_ms=1500",
          "bfd.nonsensitive.db.hikari.keepalive_timeout_ms=180000",
          "bfd.nonsensitive.db.hikari.validation_timeout_ms=1000",
          "bfd.nonsensitive.db.hikari.max_connection_lifetime_ms=1800000",
          "bfd.nonsensitive.db.wrapper.base_preset=E",
          "bfd.nonsensitive.db.wrapper.plugins_csv=singleNodeHostOverride,initialConnection,auroraConnectionTracker,failover2,efm2",
          "bfd.nonsensitive.db.wrapper.host_selector_strategy=leastConnections",
          "bfd.nonsensitive.db.wrapper.cluster_topology_refresh_rate_ms=10000",
          "bfd.nonsensitive.db.wrapper.instance_state_monitor_refresh_rate_ms=5000");

  private final ApplicationContextRunner runner =
      new ApplicationContextRunner()
          .withUserConfiguration(EnableConfiguration.class)
          .withBean(AwsCredentialsProvider.class, AnonymousCredentialsProvider::create)
          .withBean(AwsRegionProvider.class, () -> () -> Region.US_EAST_1);

  /** Verify that prod SOPS values bind and produce the expected DatabaseOptions. */
  @Test
  void verifyDatabaseOptionsBinding() {
    // singleNodeHostOverride must be first.
    var expectedPlugins =
        List.of(
            SingleNodeHostOverrideConnectionPluginFactory.class,
            AuroraInitialConnectionStrategyPluginFactory.class,
            AuroraConnectionTrackerPluginFactory.class,
            FailoverConnectionPluginFactory.class,
            HostMonitoringConnectionPluginFactory.class);
    var expectedHikari =
        DatabaseOptions.HikariOptions.builder()
            .maximumPoolSize(80)
            .minimumIdleConnections(20)
            .idleTimeoutMs(900_000L)
            .initializationFailTimeoutMs(-1L)
            .connectionTimeoutMs(1_500L)
            .keepaliveTimeMs(180_000L)
            .validationTimeoutMs(1_000L)
            .maxConnectionLifetimeMs(1_800_000L)
            .build();

    runner
        .withPropertyValues(PROD_PROPERTIES.toArray(String[]::new))
        .run(
            context -> {
              var options = context.getBean(Configuration.class).getDatabaseOptions();
              var wrapper = options.getAwsJdbcWrapperOptions();

              assertTrue(wrapper.useCustomPreset());
              assertEquals("leastConnections", wrapper.getHostSelectorStrategy());
              assertEquals(10_000L, wrapper.getClusterTopologyRefreshRateMs());
              assertEquals(5_000L, wrapper.getInstanceStateMonitorRefreshRateMs());
              assertEquals(expectedPlugins, wrapper.getPlugins());
              assertEquals(expectedHikari, options.getHikariOptions());
            });
  }

  /** Verify that a missing plugin list falls back to the base preset. */
  @Test
  void verifyMissingPluginsUsesBasePreset() {
    var properties =
        PROD_PROPERTIES.stream()
            .filter(p -> !p.startsWith("bfd.nonsensitive.db.wrapper.plugins_csv"))
            .toArray(String[]::new);

    runner
        .withPropertyValues(properties)
        .run(
            context -> {
              var wrapper =
                  context
                      .getBean(Configuration.class)
                      .getDatabaseOptions()
                      .getAwsJdbcWrapperOptions();

              assertFalse(wrapper.useCustomPreset());
              assertTrue(wrapper.getPlugins().isEmpty());
            });
  }

  /**
   * Verify that an unknown plugin code fails.
   *
   * @param pluginsCsv plugin list containing an invalid code
   */
  @ParameterizedTest
  @ValueSource(strings = {"failover2,Failover2", "singleNodeHostOverride,notAPlugin"})
  void verifyUnknownPluginCodeFails(String pluginsCsv) {
    runner
        .withPropertyValues(PROD_PROPERTIES.toArray(String[]::new))
        .withPropertyValues("bfd.nonsensitive.db.wrapper.plugins_csv=" + pluginsCsv)
        .run(
            context -> {
              var config = context.getBean(Configuration.class);

              assertThrows(IllegalArgumentException.class, config::getDatabaseOptions);
            });
  }

  /** Registers {@link Configuration} as a {@code @ConfigurationProperties} bean. */
  @EnableConfigurationProperties(Configuration.class)
  static class EnableConfiguration {}
}
