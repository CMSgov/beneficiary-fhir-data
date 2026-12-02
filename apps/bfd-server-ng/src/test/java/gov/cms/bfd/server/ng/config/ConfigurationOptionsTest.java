package gov.cms.bfd.server.ng.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import gov.cms.bfd.sharedutils.database.DatabaseOptions;
import gov.cms.bfd.sharedutils.database.SingleNodeHostOverrideConnectionPluginFactory;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import software.amazon.jdbc.plugin.AuroraConnectionTrackerPluginFactory;
import software.amazon.jdbc.plugin.AuroraInitialConnectionStrategyPluginFactory;
import software.amazon.jdbc.plugin.efm2.HostMonitoringConnectionPluginFactory;
import software.amazon.jdbc.plugin.failover2.FailoverConnectionPluginFactory;

/** Verifies that server-ng wrapper and Hikari configuration reaches {@link DatabaseOptions}. */
class ConfigurationOptionsTest {

  /** Plugin list as deployed in prod SOPS. */
  private static final String PROD_PLUGINS =
      "singleNodeHostOverride,initialConnection,auroraConnectionTracker,failover2,efm2";

  /** Plugin factories expected for {@link #PROD_PLUGINS}, in order. */
  private static final List<Class<?>> PROD_PLUGIN_FACTORIES =
      List.of(
          SingleNodeHostOverrideConnectionPluginFactory.class,
          AuroraInitialConnectionStrategyPluginFactory.class,
          AuroraConnectionTrackerPluginFactory.class,
          FailoverConnectionPluginFactory.class,
          HostMonitoringConnectionPluginFactory.class);

  /**
   * Prod SOPS values enable the custom preset, pass the host selector through, keep plugin order
   * (with {@code singleNodeHostOverride} first), and carry every Hikari setting.
   */
  @Test
  void prodValuesEnableCustomPreset() {
    final var config = newConfiguration();
    final var db = config.getNonsensitive().getDb();

    // values from /bfd/prod/server-ng/nonsensitive/db/wrapper/*
    db.getWrapper().setPluginsCsv(PROD_PLUGINS);
    db.getWrapper().setHostSelectorStrategy("leastConnections");

    // values from /bfd/prod/server-ng/nonsensitive/db/hikari/*
    db.getHikari().setMaxPoolSize(80);
    db.getHikari().setMinIdleConnections(20);
    db.getHikari().setIdleTimeoutMs(900_000L);
    db.getHikari().setInitFailTimeoutMs(-1L);
    db.getHikari().setConnectionTimeoutMs(1_500L);
    db.getHikari().setKeepaliveTimeoutMs(180_000L);
    db.getHikari().setValidationTimeoutMs(1_000L);
    db.getHikari().setMaxConnectionLifetimeMs(1_800_000L);

    final var options = config.getDatabaseOptions();
    final var wrapper = options.getAwsJdbcWrapperOptions();

    assertTrue(wrapper.useCustomPreset());
    assertEquals("leastConnections", wrapper.getHostSelectorStrategy());
    assertEquals(PROD_PLUGIN_FACTORIES, wrapper.getPlugins());
    assertEquals(
        DatabaseOptions.HikariOptions.builder()
            .maximumPoolSize(80)
            .minimumIdleConnections(20)
            .idleTimeoutMs(900_000L)
            .initializationFailTimeoutMs(-1L)
            .connectionTimeoutMs(1_500L)
            .keepaliveTimeMs(180_000L)
            .validationTimeoutMs(1_000L)
            .maxConnectionLifetimeMs(1_800_000L)
            .build(),
        options.getHikariOptions());
  }

  /**
   * No plugins configured means the stock base preset.
   *
   * @param pluginsCsv unset or blank plugin list
   */
  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"   "})
  void noPluginsUsesBasePreset(String pluginsCsv) {
    final var config = newConfiguration();
    config.getNonsensitive().getDb().getWrapper().setPluginsCsv(pluginsCsv);

    final var wrapper = config.getDatabaseOptions().getAwsJdbcWrapperOptions();

    assertFalse(wrapper.useCustomPreset());
    assertTrue(wrapper.getPlugins().isEmpty());
  }

  /**
   * An unknown or miscased plugin code fails instead of being silently dropped.
   *
   * @param pluginsCsv plugin list containing an invalid code
   */
  @ParameterizedTest
  @ValueSource(strings = {"failover2,Failover2", "singleNodeHostOverride,notAPlugin"})
  void unknownPluginCodeFails(String pluginsCsv) {
    final var config = newConfiguration();
    config.getNonsensitive().getDb().getWrapper().setPluginsCsv(pluginsCsv);

    assertThrows(IllegalArgumentException.class, config::getDatabaseOptions);
  }

  /**
   * Builds a {@link Configuration} with database credentials set, so {@link DatabaseOptions}
   * validation passes. The default {@code local} environment builds the JDBC URL from {@code
   * localhost}, so no RDS lookup happens.
   *
   * @return configuration ready for {@link Configuration#getDatabaseOptions()}
   */
  private static Configuration newConfiguration() {
    final var config = new Configuration();
    config.getSensitive().getDb().setUsername("user");
    config.getSensitive().getDb().setPassword("pass");
    return config;
  }
}
