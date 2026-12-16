package gov.cms.bfd.migrator.app;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.zaxxer.hikari.HikariDataSource;
import java.util.List;
import java.util.Properties;
import org.hibernate.HibernateException;
import org.hibernate.SessionFactory;
import org.hibernate.annotations.TimeZoneStorageType;
import org.hibernate.boot.cfgxml.spi.CfgXmlAccessService;
import org.hibernate.boot.model.naming.PhysicalNamingStrategy;
import org.hibernate.boot.model.naming.PhysicalNamingStrategyStandardImpl;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.classloading.internal.ClassLoaderServiceImpl;
import org.hibernate.boot.registry.classloading.spi.ClassLoaderService;
import org.hibernate.boot.registry.selector.spi.StrategySelector;
import org.hibernate.boot.spi.SessionFactoryOptions;
import org.hibernate.cfg.Configuration;
import org.hibernate.dialect.Dialect;
import org.hibernate.dialect.TimeZoneSupport;
import org.hibernate.engine.config.spi.ConfigurationService;
import org.hibernate.engine.jdbc.env.spi.JdbcEnvironment;
import org.hibernate.engine.jdbc.spi.JdbcServices;
import org.hibernate.tool.hbm2ddl.SchemaValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

/** Tests the functionality of the HibernateValidator. */
public class HibernateValidatorTest {

  /** The Hibernate validator under test. */
  HibernateValidator hibernateValidator;

  /** A mock Data source. */
  @Mock HikariDataSource dataSource;

  /** A mock schema validator. */
  @Mock SchemaValidator mockSchemaValidator;

  /** A mock Configuration. */
  @Mock Configuration configuration;

  /** A mock session factory. */
  @Mock SessionFactory mockSessionFactory;

  /** Sets up mocks needed for each test. */
  @BeforeEach
  public void setup() {
    MockitoAnnotations.openMocks(this);
    setupHibernateMocks();
    /* Set the package to a spot that will find an annotated entity,
    to pass the validation that we have at least one class */
    List<String> packagesToScan = List.of("gov.cms.bfd.model.rif");
    hibernateValidator = new HibernateValidator(dataSource, packagesToScan);
    hibernateValidator.setSchemaValidator(mockSchemaValidator);
    hibernateValidator.setHibernateConfiguration(configuration);
    when(configuration.buildSessionFactory(any())).thenReturn(mockSessionFactory);
  }

  /**
   * Sets up the Hibernate mocks needed to create a mock validator. Most of these are just for
   * getting past the NPEs, as we don't connect to a real DB as part of most of the tests and don't
   * need to actually set up most of the Hibernate internals.
   */
  private void setupHibernateMocks() {
    SessionFactoryOptions sessionFactoryOptions = mock(SessionFactoryOptions.class);
    when(mockSessionFactory.getSessionFactoryOptions()).thenReturn(sessionFactoryOptions);
    StandardServiceRegistry mockRegistry = mock(StandardServiceRegistry.class);
    when(sessionFactoryOptions.getServiceRegistry()).thenReturn(mockRegistry);
    // As of Hibernate 6.6, internal metadata-building code resolves services via
    // requireService(...) rather than getService(...). Delegate requireService to the
    // getService stubs below so the existing mocks continue to satisfy those lookups.
    when(mockRegistry.requireService(any()))
        .thenAnswer(invocation -> mockRegistry.getService(invocation.getArgument(0)));
    when(configuration.getProperties()).thenReturn(new Properties());
    ConfigurationService configurationService = mock(ConfigurationService.class);
    when(configurationService.getSetting(
            any(), any(ConfigurationService.Converter.class), anyString()))
        .thenReturn(null);
    when(configurationService.getSetting(
            any(), any(ConfigurationService.Converter.class), anyBoolean()))
        .thenReturn(false);
    when(mockRegistry.getService(ConfigurationService.class)).thenReturn(configurationService);
    StrategySelector strategySelector = mock(StrategySelector.class);
    PhysicalNamingStrategy namingStrategy = mock(PhysicalNamingStrategy.class);
    when(strategySelector.resolveDefaultableStrategy(
            PhysicalNamingStrategy.class, null, PhysicalNamingStrategyStandardImpl.INSTANCE))
        .thenReturn(namingStrategy);
    when(mockRegistry.getService(StrategySelector.class)).thenReturn(strategySelector);
    // As of Hibernate 7, metadata building resolves real classes through the ClassLoaderService,
    // so use the actual implementation rather than a mock.
    ClassLoaderService classLoaderService = new ClassLoaderServiceImpl();
    when(mockRegistry.getService(ClassLoaderService.class)).thenReturn(classLoaderService);
    CfgXmlAccessService cfxService = mock(CfgXmlAccessService.class);
    when(mockRegistry.getService(CfgXmlAccessService.class)).thenReturn(cfxService);
    JdbcServices jdbcService = mock(JdbcServices.class);
    when(mockRegistry.getService(JdbcServices.class)).thenReturn(jdbcService);
    Dialect dialect = mock(Dialect.class);
    when(jdbcService.getDialect()).thenReturn(dialect);
    JdbcEnvironment jdbcEnv = mock(JdbcEnvironment.class);
    when(mockRegistry.getService(JdbcEnvironment.class)).thenReturn(jdbcEnv);
    when(jdbcService.getJdbcEnvironment()).thenReturn(jdbcEnv);
    when(jdbcEnv.getDialect()).thenReturn(dialect);
    when(dialect.getTimeZoneSupport()).thenReturn(TimeZoneSupport.NATIVE);
    when(configurationService.getSetting(
            matches("hibernate.timezone.default_storage"),
            any(ConfigurationService.Converter.class),
            any(TimeZoneStorageType.class)))
        .thenReturn(TimeZoneStorageType.DEFAULT);
  }

  /**
   * Test run hibernate validation when no classes are found for the given packages, expect failure.
   */
  @Test
  public void testRunHibernateValidationWhenNoClassesFoundExpectFailure() {
    // Given
    List<String> packagesToScan = List.of("package.doesnt.exist");
    hibernateValidator = new HibernateValidator(dataSource, packagesToScan);
    hibernateValidator.setSchemaValidator(mockSchemaValidator);
    hibernateValidator.setHibernateConfiguration(configuration);
    when(configuration.buildSessionFactory(any())).thenReturn(mockSessionFactory);

    // When
    boolean result = hibernateValidator.runHibernateValidation();

    // Then
    assertFalse(result);
  }

  /**
   * Test run hibernate validation when classes are found for the given packages, and those classes
   * are valid against the schema (i.e. are validated and throw no exceptions), expect the run
   * method returns true signaling success.
   */
  @Test
  public void testRunHibernateValidationWhenValidSchemaExpectSuccess() {
    // The default test setup should pass, so test that

    // When
    boolean result = hibernateValidator.runHibernateValidation();

    // Then
    assertTrue(result);
  }

  /**
   * Test run hibernate validation when classes are found for the given packages, and there is a
   * validation failure (which throws a HibernateException) the run method returns false signaling
   * failure.
   */
  @Test
  public void testRunHibernateValidationWhenInvalidSchemaExpectFailure() {
    // Given
    doThrow(new HibernateException("bad validation")).when(mockSchemaValidator).validate(any());

    // When
    boolean result = hibernateValidator.runHibernateValidation();

    // Then
    assertFalse(result);
  }

  /**
   * Test run hibernate validation when classes are found for the given packages, and there is an
   * unexpected exception in Hibernate or the Hibernate setup the run method returns false signaling
   * failure.
   */
  @Test
  public void testRunHibernateValidationWhenUnexpectedHibernateExceptionExpectFailure() {
    // Given
    doThrow(new RuntimeException("unexpected error")).when(mockSchemaValidator).validate(any());

    // When
    boolean result = hibernateValidator.runHibernateValidation();

    // Then
    assertFalse(result);
  }
}
