package com.rollbar.api.logging;

/**
 * Substitutes {@code {}} placeholders in a log message.
 *
 * <p>
 * The rules match SLF4J's formatter so that a message reads the same whether it was rendered by
 * SLF4J or by the console fallback:
 * </p>
 *
 * <ul>
 *   <li>Placeholders are filled positionally from the arguments.</li>
 *   <li>A trailing {@link Throwable} is always taken as the exception to report, and is never
 *       consumed by a placeholder. {@code format("failed: {}", exception)} therefore yields the
 *       message {@code "failed: {}"} plus the exception, not the exception's text inline.</li>
 *   <li>A placeholder with no remaining argument is left as is.</li>
 * </ul>
 */
public final class MessageFormatter {

  private static final String PLACEHOLDER = "{}";

  private static final String BROKEN_TO_STRING = "[FAILED toString()]";

  private MessageFormatter() {
  }

  /**
   * Formats a message and separates out the exception to report, if any.
   *
   * @param format the message, optionally containing {@code {}} placeholders.
   * @param arguments the placeholder values, optionally ending with a {@link Throwable}.
   * @return the formatted message, never null.
   */
  public static FormattedMessage format(String format, Object... arguments) {
    Throwable throwable = trailingThrowable(arguments);
    int substitutable = (arguments == null ? 0 : arguments.length) - (throwable == null ? 0 : 1);
    return new FormattedMessage(substitute(format, arguments, substitutable), throwable);
  }

  private static Throwable trailingThrowable(Object[] arguments) {
    if (arguments == null || arguments.length == 0) {
      return null;
    }
    Object last = arguments[arguments.length - 1];
    return last instanceof Throwable ? (Throwable) last : null;
  }

  private static String substitute(String format, Object[] arguments, int substitutable) {
    if (format == null || substitutable <= 0) {
      return format;
    }

    StringBuilder builder = new StringBuilder(format.length() + 32);
    int cursor = 0;
    int used = 0;

    while (used < substitutable) {
      int placeholder = format.indexOf(PLACEHOLDER, cursor);
      if (placeholder < 0) {
        break;
      }
      builder.append(format, cursor, placeholder).append(asString(arguments[used]));
      cursor = placeholder + PLACEHOLDER.length();
      used++;
    }

    return builder.append(format, cursor, format.length()).toString();
  }

  private static String asString(Object argument) {
    try {
      return String.valueOf(argument);
    } catch (Throwable e) {
      // A broken toString in application data must never break the notifier's own logging.
      return BROKEN_TO_STRING;
    }
  }

  /**
   * A formatted message together with the exception that should accompany it, if any.
   */
  public static final class FormattedMessage {

    private final String message;

    private final Throwable throwable;

    FormattedMessage(String message, Throwable throwable) {
      this.message = message;
      this.throwable = throwable;
    }

    /**
     * Get the message with its placeholders substituted.
     *
     * @return the message.
     */
    public String getMessage() {
      return message;
    }

    /**
     * Get the exception to report alongside the message.
     *
     * @return the throwable, or null if the arguments did not end with one.
     */
    public Throwable getThrowable() {
      return throwable;
    }
  }
}
