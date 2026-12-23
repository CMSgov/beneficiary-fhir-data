package gov.cms.bfd.sharedutils.database;

import gov.cms.bfd.sharedutils.config.AwsClientConfig;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.services.rds.RdsClient;
import software.amazon.jdbc.dialect.AuroraPgDialect;
import software.amazon.jdbc.dialect.Dialect;
import software.amazon.jdbc.dialect.HostListProviderSupplier;
import software.amazon.jdbc.hostlistprovider.AuroraTopologyUtils;
import software.amazon.jdbc.hostlistprovider.HostListProvider;

/**
 * Custom {@link Dialect} that is exactly the same as the {@link AuroraPgDialect} in all but the
 * {@link HostListProvider}s it supplies. The custom {@link StateAwareMonitoringRdsHostListProvider}
 * provided by this {@link Dialect} spawns a thread that periodically queries the RDS API for the
 * status of RDS instances. This result is used to filter any host from the cluster topology that is
 * in the {@code creating} status so that the Wrapper does not attempt to make connections to
 * unready hosts.
 */
@AllArgsConstructor(access = AccessLevel.PROTECTED) // Implies @VisibleForTesting
public class StateAwareAuroraPgDialect extends AuroraPgDialect {

  /** Used for RDS API calls by the {@link StateAwareMonitoringRdsHostListProvider}. */
  private final RdsClient rdsClient;

  @Override
  public HostListProviderSupplier getHostListProviderSupplier() {
    return (properties, initialUrl, servicesContainer) -> {
      var topologyUtils =
          new AuroraTopologyUtils(this, servicesContainer.getPluginService().getHostSpecBuilder());

      return new StateAwareMonitoringRdsHostListProvider(
          topologyUtils, properties, initialUrl, servicesContainer, rdsClient);
    };
  }

  /**
   * Creates an instance of {@link StateAwareAuroraPgDialect} with the given {@link AwsClientConfig}
   * used for creating a {@link RdsClient}.
   *
   * @param awsClientConfig AWS config used to create a {@link RdsClient}
   * @return a new {@link StateAwareAuroraPgDialect}
   */
  public static StateAwareAuroraPgDialect createWithAwsConfig(AwsClientConfig awsClientConfig) {
    return new StateAwareAuroraPgDialect(createRdsClient(awsClientConfig));
  }

  /**
   * Creates a {@link RdsClient}.
   *
   * @param awsClientConfig the AWS client configuration to use for the {@link RdsClient}
   * @return the RDS client
   */
  private static RdsClient createRdsClient(AwsClientConfig awsClientConfig) {
    final var rdsClientBuilder = RdsClient.builder();
    awsClientConfig.configureAwsService(rdsClientBuilder);
    rdsClientBuilder.credentialsProvider(DefaultCredentialsProvider.builder().build());
    return rdsClientBuilder.build();
  }
}
