package com.rollbar.api.logging;

/**
 * A {@link Logger} that delegates to SLF4J.
 *
 * <p>
 * Used automatically when SLF4J is on the classpath, which keeps behaviour identical for the
 * applications that already route the notifier's diagnostics through it. Every call is handed
 * straight to SLF4J, including placeholder substitution, so formatting is SLF4J's own.
 * </p>
 *
 * <p>
 * This class is only ever loaded after {@link LoggerFactory} has confirmed SLF4J is present.
 * Referring to SLF4J types from anywhere that is loaded unconditionally would defeat the point of
 * the dependency being optional. Note that {@code org.slf4j.Logger} and
 * {@code org.slf4j.LoggerFactory} are spelled out in full below rather than imported, because
 * their simple names collide with this package's own.
 * </p>
 */
final class Slf4jLogger implements Logger {

  private final org.slf4j.Logger delegate;

  Slf4jLogger(org.slf4j.Logger delegate) {
    this.delegate = delegate;
  }

  static LoggerProvider provider() {
    return new Slf4jLoggerProvider();
  }

  @Override
  public boolean isDebugEnabled() {
    return delegate.isDebugEnabled();
  }

  @Override
  public void debug(String message) {
    delegate.debug(message);
  }

  @Override
  public void debug(String format, Object... arguments) {
    delegate.debug(format, arguments);
  }

  @Override
  public void info(String message) {
    delegate.info(message);
  }

  @Override
  public void info(String format, Object... arguments) {
    delegate.info(format, arguments);
  }

  @Override
  public void warn(String message) {
    delegate.warn(message);
  }

  @Override
  public void warn(String format, Object... arguments) {
    delegate.warn(format, arguments);
  }

  @Override
  public void error(String message) {
    delegate.error(message);
  }

  @Override
  public void error(String format, Object... arguments) {
    delegate.error(format, arguments);
  }

  private static final class Slf4jLoggerProvider implements LoggerProvider {
    @Override
    public Logger getLogger(String name) {
      return new Slf4jLogger(org.slf4j.LoggerFactory.getLogger(name));
    }
  }
}
