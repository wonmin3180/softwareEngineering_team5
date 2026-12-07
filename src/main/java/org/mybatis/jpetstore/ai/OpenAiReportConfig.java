/*
 *    Copyright 2010-2026 the original author or authors.
 *
 *    Licensed under the Apache License, Version 2.0 (the "License");
 *    you may not use this file except in compliance with the License.
 *    You may obtain a copy of the License at
 *
 *       https://www.apache.org/licenses/LICENSE-2.0
 *
 *    Unless required by applicable law or agreed to in writing, software
 *    distributed under the License is distributed on an "AS IS" BASIS,
 *    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *    See the License for the specific language governing permissions and
 *    limitations under the License.
 */
package org.mybatis.jpetstore.ai;

import java.util.Map;

/** Explicit opt-in configuration. Construction never performs network I/O. */
public final class OpenAiReportConfig {
  public static final String ENDPOINT = "https://api.openai.com/v1/responses";
  private final boolean enabled;
  private final String apiKey;
  private final String model;
  private final String reasoningEffort;
  private final int connectTimeoutMillis;
  private final int requestTimeoutMillis;
  private final int maxOutputTokens;

  private OpenAiReportConfig(Map<String, String> env) {
    String flag = value(env, "REPORT_OPENAI_ENABLED", "false");
    if (!"true".equals(flag) && !"false".equals(flag)) {
      throw new IllegalArgumentException("REPORT_OPENAI_ENABLED must be true or false");
    }
    enabled = Boolean.parseBoolean(flag);
    apiKey = value(env, "OPENAI_API_KEY", "");
    model = value(env, "REPORT_OPENAI_MODEL", "");
    reasoningEffort = value(env, "REPORT_OPENAI_REASONING_EFFORT", "");
    if (!reasoningEffort.isEmpty()
        && !java.util.Arrays.asList("none", "minimal", "low", "medium", "high", "xhigh").contains(reasoningEffort)) {
      throw new IllegalArgumentException("Unsupported REPORT_OPENAI_REASONING_EFFORT");
    }
    connectTimeoutMillis = positive(env, "REPORT_OPENAI_CONNECT_TIMEOUT_MS", 5000);
    requestTimeoutMillis = positive(env, "REPORT_OPENAI_REQUEST_TIMEOUT_MS", 60000);
    maxOutputTokens = positive(env, "REPORT_OPENAI_MAX_OUTPUT_TOKENS", 4096);
    if (connectTimeoutMillis > requestTimeoutMillis) {
      throw new IllegalArgumentException("Connect timeout must not exceed request timeout");
    }
    if (enabled && (apiKey.isEmpty() || model.isEmpty())) {
      throw new IllegalArgumentException("Enabled OpenAI reports require OPENAI_API_KEY and REPORT_OPENAI_MODEL");
    }
  }

  public static OpenAiReportConfig fromEnvironment(Map<String, String> env) {
    return new OpenAiReportConfig(java.util.Objects.requireNonNull(env, "env"));
  }

  private static String value(Map<String, String> env, String name, String fallback) {
    String value = env.get(name);
    return value == null ? fallback : value.trim();
  }

  private static int positive(Map<String, String> env, String name, int fallback) {
    try {
      int value = Integer.parseInt(value(env, name, Integer.toString(fallback)));
      if (value > 0) {
        return value;
      }
    } catch (NumberFormatException ignored) {
      // Do not include supplied configuration values in errors.
    }
    throw new IllegalArgumentException(name + " must be a positive integer");
  }

  public boolean isEnabled() {
    return enabled;
  }

  public String getModel() {
    return model;
  }

  public String getReasoningEffort() {
    return reasoningEffort;
  }

  public int getConnectTimeoutMillis() {
    return connectTimeoutMillis;
  }

  public int getRequestTimeoutMillis() {
    return requestTimeoutMillis;
  }

  public int getMaxOutputTokens() {
    return maxOutputTokens;
  }

  public int getMaxRetries() {
    return 0;
  }

  // Package-private: never serialize config or log this header.
  String authorizationHeader() {
    return "Bearer " + apiKey;
  }
}
