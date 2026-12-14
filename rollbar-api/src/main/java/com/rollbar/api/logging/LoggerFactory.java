package com.rollbar.api.logging;

/**
 * Entry point for the notifier's internal logging.
 *
 * <p>
 * The backend is chosen once, on first use:
 * </p>
 *
 * <ol>
 *   <li>The {@code rollbar.logger} system property, when set to {@code slf4j}, {@code console} or
 *       {@code none}.</li>
 *   <li>SLF4J, when {@code org.slf4j.LoggerFactory} is on the classpath. Applications that
 *       already route the notifier's diagnostics through SLF4J keep working unchanged.</li>
 *   <li>{@link ConsoleLogger}, which writes warnings and errors to {@link System#err}.</li>
 * </ol>
 *
 * <p>
 * Call {@link #setProvider(LoggerProvider)} to override the choice programmatically, before
 * creating the notifier.
 * </p>
 */
public final class LoggerFactory {

  /**
   * System property selecting the backend: {@code slf4j}, {@code console} or {@code none}.
   */
  public static final String PROVIDER_PROPERTY = "rollbar.logger";

  private static final String SLF4J = "slf4j";

  private static final String CONSOLE = "console";

  private static final String NONE = "none";

  private static final String SLF4J_FACTORY = "org.slf4j.LoggerFactory";

  private static final Object LOCK = new Object();

  private static volatile LoggerProvider provider;

  private LoggerFactory() {
  }

  /**
   * Get the logger for a class.
   *
   * @param clazz the class doing the logging.
   * @return the logger, never null.
   */
  public static Logger getLogger(Class<?> clazz) {
    return getLogger(clazz == null ? "com.rollbar" : clazz.getName());
  }

  /**
   * Get the logger for a name.
   *
   * @param name the logger name.
   * @return the logger, never null.
   */
  public static Logger getLogger(String name) {
    try {
      Logger logger = provider().getLogger(name);
      return logger == null ? NoOpLogger.getInstance() : logger;
    } catch (Throwable e) {
      // A broken provider must not stop the notifier from being constructed.
      return NoOpLogger.getInstance();
    }
  }

  /**
   * Route the notifier's diagnostics through a provider of your own.
   *
   * <p>
   * Loggers already handed out keep their previous backend, so this should be called before the
   * notifier is created. Passing null restores the automatic choice.
   * </p>
   *
   * @param loggerProvider the provider, or null to reset.
   */
  public static void setProvider(LoggerProvider loggerProvider) {
    synchronized (LOCK) {
      provider = loggerProvider;
    }
  }

  private static LoggerProvider provider() {
    LoggerProvider current = provider;
    if (current != null) {
      return current;
    }

    synchronized (LOCK) {
      if (provider == null) {
        provider = resolveProvider();
      }
      return provider;
    }
  }

  private static LoggerProvider resolveProvider() {
    String configured = SystemProperties.get(PROVIDER_PROPERTY);

    if (NONE.equalsIgnoreCase(configured)) {
      return NoOpLogger.provider();
    }
    if (CONSOLE.equalsIgnoreCase(configured)) {
      return ConsoleLogger.provider();
    }
    if (SLF4J.equalsIgnoreCase(configured)) {
      LoggerProvider slf4j = slf4jProvider();
      // Asked for explicitly but unavailable: say so on the console rather than going silent.
      return slf4j != null ? slf4j : ConsoleLogger.provider();
    }

    LoggerProvider slf4j = isSlf4jAvailable() ? slf4jProvider() : null;
    return slf4j != null ? slf4j : ConsoleLogger.provider();
  }

  private static boolean isSlf4jAvailable() {
    try {
      Class.forName(SLF4J_FACTORY);
      return true;
    } catch (Throwable e) {
      return false;
    }
  }

  /**
   * Builds the SLF4J backed provider, or returns null when SLF4J cannot be used.
   *
   * <p>
   * {@link Slf4jLogger} is the only class here that touches SLF4J types, and it is loaded by this
   * method alone. If SLF4J is absent the attempt fails with {@link NoClassDefFoundError}, which is
   * why this catches {@link Throwable} rather than just exceptions.
   * </p>
   */
  private static LoggerProvider slf4jProvider() {
    try {
      return Slf4jLogger.provider();
    } catch (Throwable e) {
      return null;
    }
  }
}
