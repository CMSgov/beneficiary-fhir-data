package gov.cms.bfd.server.ng.config;

import static java.util.Map.entry;
import static org.junit.jupiter.api.Assertions.*;

import gov.cms.bfd.sharedutils.database.DatabaseOptions;
import gov.cms.bfd.sharedutils.database.SingleNodeHostOverrideConnectionPluginFactory;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.context.properties.bind.BindContext;
import org.springframework.boot.context.properties.bind.BindHandler;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.ConfigurationPropertyName;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;
import software.amazon.jdbc.plugin.AuroraConnectionTrackerPluginFactory;
import software.amazon.jdbc.plugin.AuroraInitialConnectionStrategyPluginFactory;
import software.amazon.jdbc.plugin.efm2.HostMonitoringConnectionPluginFactory;
import software.amazon.jdbc.plugin.failover2.FailoverConnectionPluginFactory;

/**
 * Unit tests for binding SSM properties onto {@link Configuration}. Keys use the {@code bfd.}
 * prefixed form produced by {@code aws-parameterstore:/bfd/<env>/server-ng?prefix=bfd.}.
 */
public class ConfigurationOptionsTest {

  /** Prod server-ng SOPS values. */
  private static final Map<String, String> PROD_SOPS =
      Map.ofEntries(
          entry("bfd.sensitive.db.username", "user"),
          entry("bfd.sensitive.db.password", "pass"),
          entry("bfd.nonsensitive.db.hikari.max_pool_size", "80"),
          entry("bfd.nonsensitive.db.hikari.min_idle_connections", "20"),
          entry("bfd.nonsensitive.db.hikari.idle_timeout_ms", "900000"),
          entry("bfd.nonsensitive.db.hikari.init_fail_timeout_ms", "-1"),
          entry("bfd.nonsensitive.db.hikari.connection_timeout_ms", "1500"),
          entry("bfd.nonsensitive.db.hikari.keepalive_timeout_ms", "180000"),
          entry("bfd.nonsensitive.db.hikari.validation_timeout_ms", "1000"),
          entry("bfd.nonsensitive.db.hikari.max_connection_lifetime_ms", "1800000"),
          entry("bfd.nonsensitive.db.wrapper.base_preset", "E"),
          entry(
              "bfd.nonsensitive.db.wrapper.plugins_csv",
              "singleNodeHostOverride,initialConnection,auroraConnectionTracker,failover2,efm2"),
          entry("bfd.nonsensitive.db.wrapper.host_selector_strategy", "leastConnections"),
          entry("bfd.nonsensitive.db.wrapper.cluster_topology_refresh_rate_ms", "10000"),
          entry("bfd.nonsensitive.db.wrapper.instance_state_monitor_refresh_rate_ms", "5000"));

  /** Verify that prod SOPS values bind and produce the expected {@link DatabaseOptions}. */
  @Test
  void verifyProdSopsValuesBindToDatabaseOptions() {
    // Arrange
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

    // Act
    var options = bind(PROD_SOPS).getDatabaseOptions();

    // Assert
    var wrapper = options.getAwsJdbcWrapperOptions();
    assertTrue(wrapper.useCustomPreset());
    assertEquals("E", wrapper.getBasePresetCode());
    assertEquals("leastConnections", wrapper.getHostSelectorStrategy());
    assertEquals(10_000L, wrapper.getClusterTopologyRefreshRateMs());
    assertEquals(5_000L, wrapper.getInstanceStateMonitorRefreshRateMs());
    assertEquals(expectedPlugins, wrapper.getPlugins());
    assertEquals(expectedHikari, options.getHikariOptions());
  }

  /** Verify that a property with no matching field fails binding. */
  @Test
  void verifyUnboundPropertyFails() {
    // Arrange
    var sops = new HashMap<>(PROD_SOPS);
    sops.put("bfd.nonsensitive.db.wrapper.use_custom_preset", "true");

    // Act / Assert
    assertThrows(IllegalStateException.class, () -> bind(sops));
  }

  /** Verify that a missing plugin list falls back to the base preset. */
  @Test
  void verifyMissingPluginsUsesBasePreset() {
    // Arrange
    var sops = new HashMap<>(PROD_SOPS);
    sops.remove("bfd.nonsensitive.db.wrapper.plugins_csv");

    // Act
    var wrapper = bind(sops).getDatabaseOptions().getAwsJdbcWrapperOptions();

    // Assert
    assertFalse(wrapper.useCustomPreset());
    assertTrue(wrapper.getPlugins().isEmpty());
  }

  /**
   * Verify that a blank plugin list falls back to the base preset.
   *
   * @param pluginsCsv blank plugin list
   */
  @ParameterizedTest
  @ValueSource(strings = {"", "   "})
  void verifyBlankPluginsUsesBasePreset(String pluginsCsv) {
    // Arrange
    var sops = new HashMap<>(PROD_SOPS);
    sops.put("bfd.nonsensitive.db.wrapper.plugins_csv", pluginsCsv);

    // Act
    var wrapper = bind(sops).getDatabaseOptions().getAwsJdbcWrapperOptions();

    // Assert
    assertFalse(wrapper.useCustomPreset());
    assertTrue(wrapper.getPlugins().isEmpty());
  }

  /**
   * Verify that an unknown or miscased plugin code fails.
   *
   * @param pluginsCsv plugin list containing an invalid code
   */
  @ParameterizedTest
  @ValueSource(strings = {"failover2,Failover2", "singleNodeHostOverride,notAPlugin"})
  void verifyUnknownPluginCodeFails(String pluginsCsv) {
    // Arrange
    var sops = new HashMap<>(PROD_SOPS);
    sops.put("bfd.nonsensitive.db.wrapper.plugins_csv", pluginsCsv);
    var config = bind(sops);

    // Act / Assert
    assertThrows(IllegalArgumentException.class, config::getDatabaseOptions);
  }

  /**
   * Binds properties onto a new {@link Configuration} and fails if any property did not bind.
   *
   * @param properties property names and values
   * @return bound configuration
   */
  private static Configuration bind(Map<String, String> properties) {
    var config = new Configuration();
    List<ConfigurationPropertyName> bound = new ArrayList<>();
    var handler =
        new BindHandler() {
          @Override
          public Object onSuccess(
              ConfigurationPropertyName name,
              Bindable<?> target,
              BindContext context,
              Object result) {
            bound.add(name);
            return result;
          }
        };

    new Binder(new MapConfigurationPropertySource(properties))
        .bind("bfd", Bindable.ofInstance(config), handler);

    var unbound =
        properties.keySet().stream()
            .filter(key -> !bound.contains(ConfigurationPropertyName.adapt(key, '.')))
            .toList();
    if (!unbound.isEmpty()) {
      throw new IllegalStateException("Properties with no matching field: " + unbound);
    }
    return config;
  }
}
