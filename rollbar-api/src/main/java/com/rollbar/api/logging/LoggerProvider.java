package com.rollbar.api.logging;

/**
 * Creates {@link Logger loggers}, allowing the notifier's diagnostics to be routed anywhere.
 *
 * <p>
 * Register an implementation with {@link LoggerFactory#setProvider(LoggerProvider)} before
 * creating the notifier to send its internal logging to a framework other than SLF4J, or to
 * capture it in tests.
 * </p>
 */
public interface LoggerProvider {

  /**
   * Returns the logger for the given name.
   *
   * @param name the logger name, usually a fully qualified class name.
   * @return the logger, never null.
   */
  Logger getLogger(String name);
}
