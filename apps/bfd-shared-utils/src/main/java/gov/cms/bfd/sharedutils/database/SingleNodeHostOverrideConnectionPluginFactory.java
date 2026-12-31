package gov.cms.bfd.sharedutils.database;

import java.util.Properties;
import software.amazon.jdbc.ConnectionPlugin;
import software.amazon.jdbc.ConnectionPluginFactory;
import software.amazon.jdbc.util.FullServicesContainer;

/** Plugin factory for {@link SingleNodeHostOverrideConnectionPlugin}. */
public class SingleNodeHostOverrideConnectionPluginFactory implements ConnectionPluginFactory {
  @Override
  public ConnectionPlugin getInstance(FullServicesContainer servicesContainer, Properties props) {
    return new SingleNodeHostOverrideConnectionPlugin(servicesContainer.getPluginService());
  }
}
