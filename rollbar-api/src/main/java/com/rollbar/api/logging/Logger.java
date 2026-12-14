package com.rollbar.api.logging;

/**
 * Minimal logging facade used by the notifier for its own diagnostics.
 *
 * <p>
 * The notifier deliberately does not depend on a logging framework. Reporting errors is often the
 * last thing an application does before dying, and a hard dependency both forces a version choice
 * on every consumer and risks re-entrancy when the framework being instrumented is the same one
 * the notifier logs through. Instead, {@link LoggerFactory} delegates to SLF4J when it happens to
 * be on the classpath and falls back to the console otherwise.
 * </p>
 *
 * <p>
 * Messages may contain {@code {}} placeholders, substituted positionally from
 * {@code arguments}. A trailing {@link Throwable} argument is always reported as the exception
 * and is never consumed by a placeholder. Both rules match SLF4J, so output does not change
 * depending on which backend is active. See {@link MessageFormatter}.
 * </p>
 */
public interface Logger {

  /**
   * Whether debug messages are recorded, so callers can skip building an expensive message.
   *
   * @return true if debug logging is enabled.
   */
  boolean isDebugEnabled();

  /**
   * Logs a message at debug level.
   *
   * @param message the message.
   */
  void debug(String message);

  /**
   * Logs a message at debug level.
   *
   * @param format the message, optionally containing {@code {}} placeholders.
   * @param arguments the placeholder values, optionally ending with a {@link Throwable}.
   */
  void debug(String format, Object... arguments);

  /**
   * Logs a message at info level.
   *
   * @param message the message.
   */
  void info(String message);

  /**
   * Logs a message at info level.
   *
   * @param format the message, optionally containing {@code {}} placeholders.
   * @param arguments the placeholder values, optionally ending with a {@link Throwable}.
   */
  void info(String format, Object... arguments);

  /**
   * Logs a message at warn level.
   *
   * @param message the message.
   */
  void warn(String message);

  /**
   * Logs a message at warn level.
   *
   * @param format the message, optionally containing {@code {}} placeholders.
   * @param arguments the placeholder values, optionally ending with a {@link Throwable}.
   */
  void warn(String format, Object... arguments);

  /**
   * Logs a message at error level.
   *
   * @param message the message.
   */
  void error(String message);

  /**
   * Logs a message at error level.
   *
   * @param format the message, optionally containing {@code {}} placeholders.
   * @param arguments the placeholder values, optionally ending with a {@link Throwable}.
   */
  void error(String format, Object... arguments);
}
