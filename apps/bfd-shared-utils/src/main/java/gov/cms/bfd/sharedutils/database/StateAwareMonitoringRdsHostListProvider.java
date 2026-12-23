package gov.cms.bfd.sharedutils.database;

import java.sql.SQLException;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import software.amazon.awssdk.services.rds.RdsClient;
import software.amazon.jdbc.AwsWrapperProperty;
import software.amazon.jdbc.ds.AwsWrapperDataSource;
import software.amazon.jdbc.hostlistprovider.ClusterTopologyMonitor;
import software.amazon.jdbc.hostlistprovider.ClusterTopologyMonitorImpl;
import software.amazon.jdbc.hostlistprovider.RdsHostListProvider;
import software.amazon.jdbc.hostlistprovider.TopologyUtils;
import software.amazon.jdbc.util.FullServicesContainer;

/**
 * "State aware" host list provider. This variant creates the {@link
 * StateAwareClusterTopologyMonitor} when it initializes a {@link ClusterTopologyMonitor} in {@link
 * #getOrCreateMonitor()}.
 */
public class StateAwareMonitoringRdsHostListProvider extends RdsHostListProvider {

  /**
   * AWS Wrapper property that is read from the {@link AwsWrapperDataSource} {@link Properties} that
   * sets {@link #instanceStateMonitorRefreshRateMs}. Controls the refresh rate of the thread that
   * monitors the RDS API state of RDS instances retrieved from the cluster topology.
   */
  public static final AwsWrapperProperty INSTANCE_STATE_MONITOR_REFRESH_RATE_MS =
      new AwsWrapperProperty(
          "instanceStateMonitorRefreshRateMs",
          "5000",
          "Refresh rate of the thread that monitors the RDS API state of RDS instances retrieved from the cluster topology.");

  /**
   * Map {@link #clusterId}s to immutable map of instance ID to the status of the instance returned
   * by the RDS API. Periodically updated by {@link StateAwareClusterTopologyMonitor}(s) every
   * {@link #instanceStateMonitorRefreshRateMs} millisecond(s).
   */
  private final ConcurrentMap<String, Map<String, String>> clusterToHostsStateMap =
      new ConcurrentHashMap<>();

  /**
   * The rate, in milliseconds, at which the {@link StateAwareMonitoringRdsHostListProvider} will
   * monitor the state of RDS instances in the current cluster as reported by the RDS API.
   */
  private final long instanceStateMonitorRefreshRateMs;

  /** Used for {@link RdsClient#describeDBInstances()} calls to filter the topology/host list. */
  private final RdsClient rdsClient;

  /**
   * Creates an instance of {@link StateAwareMonitoringRdsHostListProvider}.
   *
   * @param topologyUtils {@link TopologyUtils}
   * @param properties the {@link AwsWrapperDataSource} properties
   * @param originalUrl the original JDBC URL
   * @param servicesContainer {@link FullServicesContainer}
   * @param rdsClient {@link RdsClient} used to check instance status
   */
  public StateAwareMonitoringRdsHostListProvider(
      final TopologyUtils topologyUtils,
      final Properties properties,
      final String originalUrl,
      final FullServicesContainer servicesContainer,
      RdsClient rdsClient) {
    super(topologyUtils, properties, originalUrl, servicesContainer);
    this.rdsClient = rdsClient;
    this.instanceStateMonitorRefreshRateMs =
        INSTANCE_STATE_MONITOR_REFRESH_RATE_MS.getLong(properties);
  }

  @Override
  protected ClusterTopologyMonitor getOrCreateMonitor() throws SQLException {
    return this.servicesContainer
        .getMonitorService()
        .runIfAbsent(
            // We provide the parent class of our custom Monitor as the suppliers map within
            // MonitorServiceImpl is unmodifiable and protected, so unless we replace
            // MonitorServiceImpl we cannot add the custom Monitor to the list of registered
            // Monitors. Fortunately, the MonitorService does not need to know what the concrete
            // type of the Monitor is for everything to work. The default settings provided for
            // ClusterTopologyMonitorImpl are perfectly fine for our Monitor, as well.
            ClusterTopologyMonitorImpl.class,
            this.clusterId,
            this.servicesContainer,
            this.properties,
            servicesContainer ->
                new StateAwareClusterTopologyMonitor(
                    clusterToHostsStateMap,
                    servicesContainer,
                    topologyUtils,
                    clusterId,
                    initialHostSpec,
                    properties,
                    instanceTemplate,
                    refreshRateNano,
                    highRefreshRateNano,
                    instanceStateMonitorRefreshRateMs,
                    rdsClient));
  }
}
