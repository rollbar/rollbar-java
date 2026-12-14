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
 *
 * <p>
 * An accompanying exception is summarised on the same line as its message, as a chain of
 * {@code type: message} segments, rather than printed as a stack trace. A library writing to a
 * console it was not configured to write to should keep that output proportionate, and the
 * summary names the failure without the volume. Set {@code rollbar.logger.stacktraces} to
 * {@code true} for full stack traces; it is independent of {@code rollbar.logger.debug}, so
 * traces can be enabled without also turning on the verbose debug output.
 * </p>
 */
public final class ConsoleLogger implements Logger {

  /**
   * System property that enables debug and info output on the console logger.
   */
  public static final String DEBUG_PROPERTY = "rollbar.logger.debug";

  /**
   * System property that prints full stack traces instead of a one line exception summary.
   */
  public static final String STACK_TRACES_PROPERTY = "rollbar.logger.stacktraces";

  private static final String PREFIX = "[Rollbar] ";

  private static final String CAUSED_BY = " <- caused by: ";

  /**
   * How far the cause chain is followed. Bounds the output, and makes a cyclic chain terminate
   * even though {@link Throwable#initCause} rejects the obvious cycles.
   */
  private static final int MAX_CAUSE_DEPTH = 5;

  private static final String TRUNCATED = " <- ...";

  private static final String BROKEN_TO_STRING = "[FAILED toString()]";

  private final String name;

  private final boolean debugEnabled;

  private final boolean stackTraces;

  private final PrintStream stream;

  /**
   * Constructor.
   *
   * @param name the logger name.
   * @param debugEnabled whether debug and info messages are written.
   * @param stackTraces whether exceptions are printed as full stack traces rather than summarised
   *                    on one line.
   * @param stream the stream to write to, not null.
   */
  public ConsoleLogger(String name, boolean debugEnabled, boolean stackTraces,
      PrintStream stream) {
    this.name = name;
    this.debugEnabled = debugEnabled;
    this.stackTraces = stackTraces;
    this.stream = stream;
  }

  /**
   * Get a provider that writes to {@link System#err}, honouring {@link #DEBUG_PROPERTY} and
   * {@link #STACK_TRACES_PROPERTY}.
   *
   * @return the provider.
   */
  public static LoggerProvider provider() {
    return new ConsoleLoggerProvider(SystemProperties.isTrue(DEBUG_PROPERTY),
        SystemProperties.isTrue(STACK_TRACES_PROPERTY));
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
      Throwable throwable = formatted.getThrowable();

      String line = PREFIX + level + " " + name + " - " + formatted.getMessage();
      if (throwable != null && !stackTraces) {
        line = line + " " + summarise(throwable);
      }

      // Held so that a message and its stack trace are not interleaved with another thread's.
      synchronized (stream) {
        stream.println(line);
        if (throwable != null && stackTraces) {
          throwable.printStackTrace(stream);
        }
      }
    } catch (Throwable e) {
      // Logging must never be the reason a call into the notifier fails.
    }
  }

  /**
   * Renders an exception as a one line chain, so that the cause is not lost. The top level
   * {@code toString} often carries a generic message, and the cause is what names the real
   * failure.
   */
  private static String summarise(Throwable throwable) {
    StringBuilder builder = new StringBuilder();
    Throwable current = throwable;

    for (int depth = 0; depth < MAX_CAUSE_DEPTH && current != null; depth++) {
      String description = describe(current);
      // A wrapper built as new Wrapper(cause) carries the cause's toString as its own message, so
      // appending the cause again would repeat it. Skip the segment but keep walking, so that
      // anything deeper in the chain is still reported.
      if (builder.indexOf(description) < 0) {
        if (builder.length() > 0) {
          builder.append(CAUSED_BY);
        }
        builder.append(description);
      }

      Throwable cause = cause(current);
      // A throwable whose cause is itself would otherwise loop until the depth cap.
      current = cause == current ? null : cause;
    }

    if (current != null) {
      builder.append(TRUNCATED);
    }
    return builder.toString();
  }

  private static String describe(Throwable throwable) {
    try {
      return String.valueOf(throwable);
    } catch (Throwable e) {
      // A throwing toString or getMessage must not cost us the whole log line.
      return BROKEN_TO_STRING;
    }
  }

  private static Throwable cause(Throwable throwable) {
    try {
      return throwable.getCause();
    } catch (Throwable e) {
      return null;
    }
  }

  private static final class ConsoleLoggerProvider implements LoggerProvider {

    private final boolean debugEnabled;

    private final boolean stackTraces;

    ConsoleLoggerProvider(boolean debugEnabled, boolean stackTraces) {
      this.debugEnabled = debugEnabled;
      this.stackTraces = stackTraces;
    }

    @Override
    public Logger getLogger(String name) {
      return new ConsoleLogger(name, debugEnabled, stackTraces, System.err);
    }
  }
}
