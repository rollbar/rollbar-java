package com.rollbar.api.logging;

import java.io.PrintStream;

/**
 * A {@link Logger} that writes to {@link System#err}, used when SLF4J is not on the classpath.
 *
 * <p>
 * Warnings and errors are always written. Debug and info are discarded unless the
 * {@code rollbar.logger.debug} system property is set to {@code true}, since they are verbose and
 * only useful while diagnosing the notifier itself.
 * </p>
 *
 * <p>
 * The reason warnings and errors are not silent by default is that they report the notifier
 * failing to do its job, for example a payload being dropped. Swallowing those would turn a
 * visible problem into an invisible one, which is the worst outcome for an error reporter.
 * Set {@code rollbar.logger} to {@code none} to silence it entirely.
 * </p>
 */
public final class ConsoleLogger implements Logger {

  /**
   * System property that enables debug and info output on the console logger.
   */
  public static final String DEBUG_PROPERTY = "rollbar.logger.debug";

  private static final String PREFIX = "[Rollbar] ";

  private final String name;

  private final boolean debugEnabled;

  private final PrintStream stream;

  /**
   * Constructor.
   *
   * @param name the logger name.
   * @param debugEnabled whether debug and info messages are written.
   * @param stream the stream to write to, not null.
   */
  public ConsoleLogger(String name, boolean debugEnabled, PrintStream stream) {
    this.name = name;
    this.debugEnabled = debugEnabled;
    this.stream = stream;
  }

  /**
   * Get a provider that writes to {@link System#err}, honouring {@link #DEBUG_PROPERTY}.
   *
   * @return the provider.
   */
  public static LoggerProvider provider() {
    return new ConsoleLoggerProvider(SystemProperties.isTrue(DEBUG_PROPERTY));
  }

  @Override
  public boolean isDebugEnabled() {
    return debugEnabled;
  }

  @Override
  public void debug(String message) {
    if (debugEnabled) {
      write("DEBUG", message, null);
    }
  }

  @Override
  public void debug(String format, Object... arguments) {
    if (debugEnabled) {
      write("DEBUG", format, arguments);
    }
  }

  @Override
  public void info(String message) {
    if (debugEnabled) {
      write("INFO", message, null);
    }
  }

  @Override
  public void info(String format, Object... arguments) {
    if (debugEnabled) {
      write("INFO", format, arguments);
    }
  }

  @Override
  public void warn(String message) {
    write("WARN", message, null);
  }

  @Override
  public void warn(String format, Object... arguments) {
    write("WARN", format, arguments);
  }

  @Override
  public void error(String message) {
    write("ERROR", message, null);
  }

  @Override
  public void error(String format, Object... arguments) {
    write("ERROR", format, arguments);
  }

  private void write(String level, String format, Object[] arguments) {
    try {
      MessageFormatter.FormattedMessage formatted = MessageFormatter.format(format, arguments);
      // Held so that a message and its stack trace are not interleaved with another thread's.
      synchronized (stream) {
        stream.println(PREFIX + level + " " + name + " - " + formatted.getMessage());
        if (formatted.getThrowable() != null) {
          formatted.getThrowable().printStackTrace(stream);
        }
      }
    } catch (Throwable e) {
      // Logging must never be the reason a call into the notifier fails.
    }
  }

  private static final class ConsoleLoggerProvider implements LoggerProvider {

    private final boolean debugEnabled;

    ConsoleLoggerProvider(boolean debugEnabled) {
      this.debugEnabled = debugEnabled;
    }

    @Override
    public Logger getLogger(String name) {
      return new ConsoleLogger(name, debugEnabled, System.err);
    }
  }
}
