package com.rollbar.api.logging;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.UnsupportedEncodingException;
import org.junit.Before;
import org.junit.Test;

public class ConsoleLoggerTest {

  private static final String UTF_8 = "UTF-8";

  private ByteArrayOutputStream buffer;

  private PrintStream stream;

  @Before
  public void setUp() throws UnsupportedEncodingException {
    buffer = new ByteArrayOutputStream();
    stream = new PrintStream(buffer, true, UTF_8);
  }

  @Test
  public void shouldWriteWarningsWithLevelAndLoggerName() {
    logger(false).warn("careful");

    assertEquals("[Rollbar] WARN com.Example - careful", output().trim());
  }

  @Test
  public void shouldWriteErrors() {
    logger(false).error("broken");

    assertTrue(output(), output().contains("[Rollbar] ERROR com.Example - broken"));
  }

  @Test
  public void shouldSubstitutePlaceholders() {
    logger(false).warn("dropped {} payloads", 3);

    assertTrue(output(), output().contains("dropped 3 payloads"));
  }

  /**
   * Warnings and errors report the notifier failing to do its job, so they are never silent.
   * Debug and info are noise unless somebody is diagnosing the notifier itself.
   */
  @Test
  public void shouldDiscardDebugAndInfoByDefault() {
    Logger logger = logger(false);

    logger.debug("quiet");
    logger.info("also quiet");

    assertEquals("", output());
    assertFalse(logger.isDebugEnabled());
  }

  @Test
  public void shouldWriteDebugAndInfoWhenEnabled() {
    Logger logger = logger(true);

    logger.debug("noisy");
    logger.info("also noisy");

    assertTrue(output(), output().contains("DEBUG com.Example - noisy"));
    assertTrue(output(), output().contains("INFO com.Example - also noisy"));
    assertTrue(logger.isDebugEnabled());
  }

  /**
   * The default keeps the output proportionate: the failure is named on one line, without a stack
   * trace this logger was never configured to print.
   */
  @Test
  public void shouldSummariseATrailingThrowableOnOneLineByDefault() {
    logger(false).error("send failed", new IllegalStateException("no route to host"));

    String output = output();
    assertEquals("[Rollbar] ERROR com.Example - send failed "
        + "java.lang.IllegalStateException: no route to host", output.trim());
    assertFalse(output, output.contains("at com.rollbar.api.logging.ConsoleLoggerTest"));
  }

  /**
   * The top level message is often generic, so dropping the cause would leave the summary saying
   * nothing useful.
   */
  @Test
  public void shouldIncludeTheCauseChainInTheSummary() {
    Exception cause = new java.net.ConnectException("Connection refused");
    logger(false).error("send failed", new IllegalStateException("wrapper", cause));

    assertTrue(output(), output().contains("java.lang.IllegalStateException: wrapper "
        + "<- caused by: java.net.ConnectException: Connection refused"));
  }

  /**
   * A wrapper built as {@code new Wrapper(cause)} takes the cause's {@code toString} as its own
   * message, which is exactly how the sender reports a failed send. Repeating the cause after it
   * would print the same text twice on the line.
   */
  @Test
  public void shouldNotRepeatACauseAlreadyQuotedByItsWrapper() {
    Exception cause = new java.net.ConnectException("Connection refused");
    logger(false).error("send failed", new IllegalStateException(cause));

    String output = output();
    assertFalse(output, output.contains("<- caused by"));
    assertEquals(1, countOccurrences(output, "Connection refused"));
  }

  @Test
  public void shouldStillReportCausesBeyondAQuotedOne() {
    Exception root = new IllegalArgumentException("the real cause");
    Exception middle = new java.net.ConnectException("Connection refused");
    middle.initCause(root);

    logger(false).error("send failed", new IllegalStateException(middle));

    assertTrue(output(), output().contains("the real cause"));
  }

  @Test
  public void shouldTruncateAVeryLongCauseChain() {
    Throwable throwable = new IllegalStateException("depth0");
    for (int i = 1; i <= 8; i++) {
      throwable = new IllegalStateException("depth" + i, throwable);
    }

    logger(false).error("send failed", throwable);

    String output = output();
    assertTrue(output, output.contains("depth8"));
    assertTrue(output, output.contains("<- ..."));
    assertFalse(output, output.contains("depth0"));
  }

  /**
   * A throwable whose cause is itself would otherwise be followed until the depth cap.
   */
  @Test
  public void shouldSurviveASelfReferencingCause() {
    Throwable selfReferencing = new IllegalStateException("loops") {
      @Override
      public synchronized Throwable getCause() {
        return this;
      }
    };

    logger(false).error("send failed", selfReferencing);

    assertTrue(output(), output().contains("loops"));
    assertFalse(output(), output().contains("<- caused by"));
  }

  @Test
  public void shouldWriteTheFullStackTraceWhenStackTracesAreEnabled() {
    new ConsoleLogger("com.Example", false, true, stream)
        .error("send failed", new IllegalStateException("no route to host"));

    String output = output();
    assertTrue(output, output.contains("send failed"));
    assertTrue(output, output.contains("java.lang.IllegalStateException: no route to host"));
    assertTrue(output, output.contains("at com.rollbar.api.logging.ConsoleLoggerTest"));
  }

  /**
   * Stack traces are controlled on their own so that they can be turned on without also enabling
   * the verbose debug output, which dumps the whole payload.
   */
  @Test
  public void shouldAllowStackTracesWithoutDebugAndDebugWithoutStackTraces() {
    new ConsoleLogger("com.Example", false, true, stream).debug("quiet");
    assertEquals("", output());

    new ConsoleLogger("com.Example", true, false, stream)
        .error("send failed", new IllegalStateException("boom"));
    assertFalse(output(), output().contains("at com.rollbar.api.logging.ConsoleLoggerTest"));
  }

  /**
   * The console logger is the fallback used while something is already going wrong, so it must
   * not be able to add a second failure on top of the first.
   */
  @Test
  public void shouldNotPropagateAFailureFromTheUnderlyingStream() {
    PrintStream broken = new PrintStream(new ByteArrayOutputStream()) {
      @Override
      public void println(String message) {
        throw new IllegalStateException("stream is gone");
      }
    };

    new ConsoleLogger("com.Example", false, false, broken).error("should not throw");
  }

  private Logger logger(boolean debugEnabled) {
    return new ConsoleLogger("com.Example", debugEnabled, false, stream);
  }

  private String output() {
    try {
      return buffer.toString(UTF_8);
    } catch (UnsupportedEncodingException e) {
      throw new IllegalStateException(e);
    }
  }

  private static int countOccurrences(String haystack, String needle) {
    int count = 0;
    int from = haystack.indexOf(needle);
    while (from >= 0) {
      count++;
      from = haystack.indexOf(needle, from + needle.length());
    }
    return count;
  }
}
