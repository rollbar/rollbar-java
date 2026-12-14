package com.rollbar.api.logging;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import com.rollbar.api.logging.MessageFormatter.FormattedMessage;
import org.junit.Test;

/**
 * The expectations here were taken from SLF4J's own formatter, so that a message reads the same
 * whichever backend rendered it.
 */
public class MessageFormatterTest {

  @Test
  public void shouldReturnThePatternWhenThereAreNoArguments() {
    FormattedMessage formatted = MessageFormatter.format("nothing to substitute");

    assertEquals("nothing to substitute", formatted.getMessage());
    assertNull(formatted.getThrowable());
  }

  @Test
  public void shouldSubstitutePlaceholdersInOrder() {
    FormattedMessage formatted = MessageFormatter.format("{} then {}", "first", "second");

    assertEquals("first then second", formatted.getMessage());
    assertNull(formatted.getThrowable());
  }

  @Test
  public void shouldRenderNullArgumentAsNull() {
    assertEquals("value is null", MessageFormatter.format("value is {}", (Object) null)
        .getMessage());
  }

  @Test
  public void shouldLeaveUnmatchedPlaceholdersUntouched() {
    assertEquals("only one and {}", MessageFormatter.format("only {} and {}", "one")
        .getMessage());
  }

  @Test
  public void shouldIgnoreExtraArgumentsWithNoPlaceholder() {
    assertEquals("just one", MessageFormatter.format("just {}", "one", "extra").getMessage());
  }

  /**
   * SLF4J never substitutes a trailing throwable into a placeholder, it reports it as the
   * exception instead. The placeholder is therefore left as is, which looks surprising but is
   * exactly what the SLF4J backend produces for the same call.
   */
  @Test
  public void shouldTakeATrailingThrowableAsTheExceptionRatherThanSubstituteIt() {
    RuntimeException error = new RuntimeException("boom");

    FormattedMessage formatted = MessageFormatter.format("failed: {}", error);

    assertEquals("failed: {}", formatted.getMessage());
    assertSame(error, formatted.getThrowable());
  }

  @Test
  public void shouldTakeATrailingThrowableAlongsideOtherArguments() {
    RuntimeException error = new RuntimeException("boom");

    FormattedMessage formatted = MessageFormatter.format("{} failed: {}", "task", error);

    assertEquals("task failed: {}", formatted.getMessage());
    assertSame(error, formatted.getThrowable());
  }

  @Test
  public void shouldTakeATrailingThrowableWhenThereIsNoPlaceholder() {
    RuntimeException error = new RuntimeException("boom");

    FormattedMessage formatted = MessageFormatter.format("it failed", error);

    assertEquals("it failed", formatted.getMessage());
    assertSame(error, formatted.getThrowable());
  }

  @Test
  public void shouldOnlyTreatTheLastArgumentAsTheException() {
    RuntimeException notTheLast = new RuntimeException("boom");

    FormattedMessage formatted = MessageFormatter.format("{} and {}", notTheLast, "tail");

    assertEquals("java.lang.RuntimeException: boom and tail", formatted.getMessage());
    assertNull(formatted.getThrowable());
  }

  @Test
  public void shouldHandleANullPattern() {
    assertNull(MessageFormatter.format(null, "unused").getMessage());
  }

  /**
   * Application data reaches the formatter, so a throwing toString must not take the notifier's
   * logging down with it.
   */
  @Test
  public void shouldSurviveAnArgumentWhoseToStringThrows() {
    Object broken = new Object() {
      @Override
      public String toString() {
        throw new IllegalStateException("toString blew up");
      }
    };

    assertEquals("value is [FAILED toString()]", MessageFormatter.format("value is {}", broken)
        .getMessage());
  }
}
