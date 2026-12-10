package gov.cms.bfd.server.ng;

import ca.uhn.fhir.rest.server.RestfulServer;
import com.fasterxml.jackson.databind.ObjectMapper;
import gov.cms.bfd.server.ng.audit.AuditEventRepository;
import gov.cms.bfd.server.ng.config.CertPartnersConfiguration;
import gov.cms.bfd.server.ng.config.Configuration;
import gov.cms.bfd.server.ng.log.AuditLogger;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.jvm.ExecutorServiceMetrics;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.servlet.Servlet;
import java.time.Clock;
import java.util.Map;
import java.util.concurrent.Executor;
import javax.annotation.Nullable;
import javax.sql.DataSource;
import org.slf4j.MDC;
import org.slf4j.spi.MDCAdapter;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.task.SimpleAsyncTaskExecutorBuilder;
import org.springframework.boot.web.server.servlet.context.ServletComponentScan;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.retry.annotation.EnableRetry;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

/** BFD Server startup class. */
@ServletComponentScan(basePackageClasses = {RestfulServer.class})
@SpringBootApplication(scanBasePackages = "gov.cms.bfd.server.ng")
@EnableConfigurationProperties(Configuration.class)
@EnableTransactionManagement
@EnableAsync
@EnableRetry(proxyTargetClass = true)
public class Application {
  /**
   * Server entrypoint.
   *
   * @param args args
   */
  public static void main(String[] args) {
    SpringApplication.run(Application.class, args);
  }

  /**
   * Creates the SQL datasource.
   *
   * @param configuration app configuration
   * @return datasource
   */
  @Bean
  public DataSource dataSource(Configuration configuration) {
    return configuration.createDataSource();
  }

  /**
   * Registers a transaction-aware shared {@link EntityManager} bean so our {@code @Repository}
   * classes can receive it via constructor injection (Lombok's {@code @AllArgsConstructor} includes
   * their {@code @PersistenceContext} field). Spring Data JPA 3.x registered this bean
   * automatically; Spring Data JPA 4 no longer does (spring-data-jpa#3926), relying instead on
   * Spring Framework 7 resolving {@code EntityManager} from the {@code EntityManagerFactory}
   * factory bean, which did not satisfy our startup wiring.
   */
  @Bean
  public EntityManager entityManager(EntityManagerFactory entityManagerFactory) {
    return SharedEntityManagerCreator.createSharedEntityManager(entityManagerFactory);
  }

  /**
   * Configures the routes for the FHIR server.
   *
   * @param restfulServer FHIR server
   * @return configured servlet
   */
  @Bean
  public ServletRegistrationBean<Servlet> hapiServletRegistration(V3Server restfulServer) {
    ServletRegistrationBean<Servlet> servletRegistrationBean = new ServletRegistrationBean<>();
    servletRegistrationBean.setServlet(restfulServer);

    servletRegistrationBean.addUrlMappings("/v3/fhir/*");

    return servletRegistrationBean;
  }

  /**
   * Configures a date that propagates throughout the application that is overridable in test
   * configurations.
   *
   * @return clock
   */
  @Bean
  public Clock systemClock() {
    return Clock.systemUTC();
  }

  /**
   * Creates the audit logger(s).
   *
   * @param configuration app configuration
   * @param auditEventRepository Audit Event Repository
   * @param objectMapper object mapper
   * @param certPartnersConfiguration certificate configuration
   * @return audit logger
   */
  @Bean
  public AuditLogger auditLogger(
      Configuration configuration,
      AuditEventRepository auditEventRepository,
      ObjectMapper objectMapper,
      CertPartnersConfiguration certPartnersConfiguration) {
    return configuration.getAuditLogger(
        auditEventRepository,
        objectMapper,
        certPartnersConfiguration.getPartnerNamesByCertificateAlias());
  }

  /**
   * Creates the DynamoDbClient.
   *
   * @param configuration app configuration
   * @return DynamoDbClient
   */
  @Bean
  public DynamoDbClient dynamoDbClient(Configuration configuration) {
    return configuration.getDynamoDbClient();
  }

  /**
   * Creates the DynamoDB table mapping for audit events. Built once in the application classloader
   * to avoid ClassCastException with DevTools restart.
   *
   * @param dynamoDbClient DynamoDB client
   * @return configured DynamoDB table for AuditEventDynamoItem
   */
  @Bean
  public DynamoDbEnhancedClient auditEventTable(DynamoDbClient dynamoDbClient) {
    return DynamoDbEnhancedClient.builder().dynamoDbClient(dynamoDbClient).build();
  }

  /**
   * Creates the custom task executor. Wraps and measures metrics from SimpleAsyncTaskExecutor.
   *
   * @param builder builder
   * @param meterRegistry the meter registry
   * @return task executor
   */
  @Bean
  public Executor taskExecutor(
      SimpleAsyncTaskExecutorBuilder builder, MeterRegistry meterRegistry) {
    var executor = builder.taskDecorator(Application::wrapWithMdcContext).build();
    return ExecutorServiceMetrics.monitor(meterRegistry, executor, "executor");
  }

  private static void copyValuesToMdc(MDCAdapter mdc, @Nullable Map<String, String> values) {
    if (values == null) {
      return;
    }
    for (var value : values.entrySet()) {
      mdc.put(value.getKey(), value.getValue());
    }
  }

  private static Runnable wrapWithMdcContext(Runnable task) {
    // Save the current MDC context to copy to the child.
    var parentMdc = MDC.getMDCAdapter();
    var parentThreadId = Thread.currentThread().threadId();

    return () -> {
      // Copy the values from the parent MDC so the child thread has the same state.
      copyValuesToMdc(MDC.getMDCAdapter(), parentMdc.getCopyOfContextMap());
      MDC.put("parentThreadId", String.valueOf(parentThreadId));
      try {
        task.run();
      } finally {
        // If new MDC values were created in the child thread, we want to copy those back to the
        // parent.
        copyValuesToMdc(parentMdc, MDC.getCopyOfContextMap());
        // Clear the child _after_ the values are copied.
        MDC.clear();
      }
    };
  }
}
