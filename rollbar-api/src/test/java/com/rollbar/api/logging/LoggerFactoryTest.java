package com.rollbar.api.logging;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class LoggerFactoryTest {

  @Before
  @After
  public void resetBackendSelection() {
    System.clearProperty(LoggerFactory.PROVIDER_PROPERTY);
    System.clearProperty(ConsoleLogger.DEBUG_PROPERTY);
    System.clearProperty(ConsoleLogger.STACK_TRACES_PROPERTY);
    LoggerFactory.setProvider(null);
  }

  /**
   * SLF4J is on this module's test classpath, which is the situation of an application that
   * already routes the notifier's diagnostics through it. Delegation must be automatic so that
   * making the dependency optional changes nothing for them.
   */
  @Test
  public void shouldDelegateToSlf4jWhenItIsOnTheClasspath() {
    Logger logger = LoggerFactory.getLogger(LoggerFactoryTest.class);

    assertTrue("expected the SLF4J backed logger but got " + logger.getClass(),
        logger instanceof Slf4jLogger);
  }

  @Test
  public void shouldUseTheNoOpBackendWhenConfiguredNone() {
    System.setProperty(LoggerFactory.PROVIDER_PROPERTY, "none");

    assertTrue(LoggerFactory.getLogger("any") instanceof NoOpLogger);
  }

  @Test
  public void shouldUseTheConsoleBackendWhenConfiguredConsole() {
    System.setProperty(LoggerFactory.PROVIDER_PROPERTY, "console");

    assertTrue(LoggerFactory.getLogger("any") instanceof ConsoleLogger);
  }

  @Test
  public void shouldIgnoreTheCaseOfTheConfiguredBackend() {
    System.setProperty(LoggerFactory.PROVIDER_PROPERTY, "NONE");

    assertTrue(LoggerFactory.getLogger("any") instanceof NoOpLogger);
  }

  @Test
  public void shouldPreferAnExplicitlyRegisteredProvider() {
    final Logger expected = NoOpLogger.getInstance();
    LoggerFactory.setProvider(new LoggerProvider() {
      @Override
      public Logger getLogger(String name) {
        return expected;
      }
    });

    assertSame(expected, LoggerFactory.getLogger("any"));
  }

  @Test
  public void shouldPassTheClassNameToTheProvider() {
    final String[] seen = new String[1];
    LoggerFactory.setProvider(new LoggerProvider() {
      @Override
      public Logger getLogger(String name) {
        seen[0] = name;
        return NoOpLogger.getInstance();
      }
    });

    LoggerFactory.getLogger(LoggerFactoryTest.class);

    assertEquals(LoggerFactoryTest.class.getName(), seen[0]);
  }

  @Test
  public void shouldTolerateANullClass() {
    assertNotNull(LoggerFactory.getLogger((Class<?>) null));
  }

  /**
   * A logging backend is never important enough to stop the notifier from being constructed, so a
   * provider that misbehaves has to degrade to silence rather than propagate.
   */
  @Test
  public void shouldFallBackToNoOpWhenTheProviderThrows() {
    LoggerFactory.setProvider(new LoggerProvider() {
      @Override
      public Logger getLogger(String name) {
        throw new IllegalStateException("provider is broken");
      }
    });

    assertTrue(LoggerFactory.getLogger("any") instanceof NoOpLogger);
  }

  @Test
  public void shouldFallBackToNoOpWhenTheProviderReturnsNull() {
    LoggerFactory.setProvider(new LoggerProvider() {
      @Override
      public Logger getLogger(String name) {
        return null;
      }
    });

    assertTrue(LoggerFactory.getLogger("any") instanceof NoOpLogger);
  }

  @Test
  public void shouldReturnToAutomaticSelectionWhenTheProviderIsCleared() {
    LoggerFactory.setProvider(new LoggerProvider() {
      @Override
      public Logger getLogger(String name) {
        return NoOpLogger.getInstance();
      }
    });
    assertTrue(LoggerFactory.getLogger("any") instanceof NoOpLogger);

    LoggerFactory.setProvider(null);

    assertTrue(LoggerFactory.getLogger("any") instanceof Slf4jLogger);
  }
}
