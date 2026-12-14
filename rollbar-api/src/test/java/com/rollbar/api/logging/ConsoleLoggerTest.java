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

  @Test
  public void shouldWriteTheStackTraceOfATrailingThrowable() {
    logger(false).error("send failed", new IllegalStateException("no route to host"));

    String output = output();
    assertTrue(output, output.contains("send failed"));
    assertTrue(output, output.contains("java.lang.IllegalStateException: no route to host"));
    assertTrue(output, output.contains("at com.rollbar.api.logging.ConsoleLoggerTest"));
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

    new ConsoleLogger("com.Example", false, broken).error("should not throw");
  }

  private Logger logger(boolean debugEnabled) {
    return new ConsoleLogger("com.Example", debugEnabled, stream);
  }

  private String output() {
    try {
      return buffer.toString(UTF_8);
    } catch (UnsupportedEncodingException e) {
      throw new IllegalStateException(e);
    }
  }
}
