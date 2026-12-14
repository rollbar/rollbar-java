package com.rollbar.api.logging;

/**
 * A {@link Logger} that discards everything.
 *
 * <p>
 * Selected by setting the {@code rollbar.logger} system property to {@code none}, which silences
 * the notifier's own diagnostics completely.
 * </p>
 */
public final class NoOpLogger implements Logger {

  private static final NoOpLogger INSTANCE = new NoOpLogger();

  private static final LoggerProvider PROVIDER = new NoOpLoggerProvider();

  private NoOpLogger() {
  }

  /**
   * Get the shared instance. The logger is stateless, so a single instance serves every name.
   *
   * @return the instance.
   */
  public static NoOpLogger getInstance() {
    return INSTANCE;
  }

  /**
   * Get a provider that hands out this logger for every name.
   *
   * @return the provider.
   */
  public static LoggerProvider provider() {
    return PROVIDER;
  }

  @Override
  public boolean isDebugEnabled() {
    return false;
  }

  @Override
  public void debug(String message) {
  }

  @Override
  public void debug(String format, Object... arguments) {
  }

  @Override
  public void info(String message) {
  }

  @Override
  public void info(String format, Object... arguments) {
  }

  @Override
  public void warn(String message) {
  }

  @Override
  public void warn(String format, Object... arguments) {
  }

  @Override
  public void error(String message) {
  }

  @Override
  public void error(String format, Object... arguments) {
  }

  private static final class NoOpLoggerProvider implements LoggerProvider {
    @Override
    public Logger getLogger(String name) {
      return INSTANCE;
    }
  }
}
