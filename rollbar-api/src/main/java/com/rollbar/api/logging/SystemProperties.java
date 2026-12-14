package com.rollbar.api.logging;

/**
 * Reads system properties without ever propagating a failure.
 *
 * <p>
 * A restrictive {@link SecurityManager} can refuse access to system properties. Since these
 * properties only select a logging backend, being unable to read them has to degrade to the
 * default rather than fail the notifier.
 * </p>
 */
final class SystemProperties {

  private SystemProperties() {
  }

  static String get(String key) {
    try {
      return System.getProperty(key);
    } catch (Throwable e) {
      return null;
    }
  }

  static boolean isTrue(String key) {
    return "true".equalsIgnoreCase(get(key));
  }
}
