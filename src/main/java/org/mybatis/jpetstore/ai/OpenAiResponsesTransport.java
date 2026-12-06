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

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.mybatis.jpetstore.dto.GeneratedReport;
import org.mybatis.jpetstore.dto.ReportGenerationContext;
import org.mybatis.jpetstore.validator.AiReportValidator;
import org.mybatis.jpetstore.validator.ReportContextValidator;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Opt-in HTTP adapter. No automatic registration, retries, or logging of payloads. */
public final class OpenAiResponsesTransport {
  static final int MAX_RESPONSE_BYTES = 1024 * 1024;
  interface ConnectionFactory {
    HttpURLConnection open() throws IOException;
  }
  private final OpenAiReportConfig config;
  private final ConnectionFactory connections;
  private final ObjectMapper mapper = new ObjectMapper()
      .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
      .enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION);

  public OpenAiResponsesTransport(OpenAiReportConfig config) {
    this(config, () -> (HttpURLConnection) new URL(OpenAiReportConfig.ENDPOINT).openConnection());
  }

  OpenAiResponsesTransport(OpenAiReportConfig config, ConnectionFactory connections) {
    this.config = java.util.Objects.requireNonNull(config);
    this.connections = java.util.Objects.requireNonNull(connections);
  }

  public JsonNode execute(com.fasterxml.jackson.databind.node.ObjectNode request) {
    if (!config.isEnabled()) throw new IllegalStateException("OpenAI is disabled");
    if (TransactionSynchronizationManager.isActualTransactionActive())
      throw new IllegalStateException("OpenAI calls must run outside a transaction");
    byte[] body = request.toString().getBytes(StandardCharsets.UTF_8);
    final HttpURLConnection connection;
    try {
      connection = connections.open(); // URL.openConnection creates a handle; no network I/O.
    } catch (IOException e) {
      throw failure(ReportGenerationException.Code.AI_UNAVAILABLE);
    }
    ExecutorService executor = Executors.newSingleThreadExecutor(task -> {
      Thread thread = new Thread(task, "openai-report-http");
      thread.setDaemon(true);
      return thread;
    });
    Future<byte[]> response = executor.submit(() -> exchange(connection, body));
    try {
      byte[] bytes = response.get(config.getRequestTimeoutMillis(), TimeUnit.MILLISECONDS);
      return parse(bytes);
    } catch (TimeoutException e) {
      throw failure(ReportGenerationException.Code.AI_TIMEOUT);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw failure(ReportGenerationException.Code.AI_UNAVAILABLE);
    } catch (ExecutionException e) {
      if (e.getCause() instanceof ReportGenerationException) {
        throw (ReportGenerationException) e.getCause();
      }
      throw failure(e.getCause() instanceof SocketTimeoutException
          ? ReportGenerationException.Code.AI_TIMEOUT : ReportGenerationException.Code.AI_UNAVAILABLE);
    } finally {
      response.cancel(true);
      executor.shutdownNow();
      // Disconnect in a daemon to avoid blocking the caller on a socket write lock.
      Thread cleanup = new Thread(connection::disconnect, "openai-report-disconnect");
      cleanup.setDaemon(true);
      cleanup.start();
    }
  }

  private byte[] exchange(HttpURLConnection connection, byte[] body) throws IOException {
    try {
      connection.setRequestMethod("POST");
      connection.setInstanceFollowRedirects(false);
      connection.setConnectTimeout(config.getConnectTimeoutMillis());
      connection.setReadTimeout(config.getRequestTimeoutMillis());
      connection.setDoOutput(true);
      connection.setUseCaches(false);
      connection.setRequestProperty("Authorization", config.authorizationHeader());
      connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
      connection.setRequestProperty("Accept", "application/json");
      // Streaming prevents HttpURLConnection from replaying a buffered POST.
      connection.setFixedLengthStreamingMode(body.length);
      try (OutputStream output = connection.getOutputStream()) {
        output.write(body);
      }
      int status = connection.getResponseCode();
      if (status < 200 || status >= 300) {
        java.util.logging.Logger
                .getLogger(OpenAiResponsesTransport.class.getName())
                .warning("OpenAI HTTP failure: status=" + status);

        throw failure(ReportGenerationException.Code.AI_UNAVAILABLE);
      }
      try (InputStream input = connection.getInputStream()) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int count;
        while ((count = input.read(buffer)) != -1) {
          if (Thread.currentThread().isInterrupted()) {
            throw new IOException("Cancelled");
          }
          if (output.size() + count > MAX_RESPONSE_BYTES) {
            throw failure(ReportGenerationException.Code.AI_INVALID_RESPONSE);
          }
          output.write(buffer, 0, count);
        }
        return output.toByteArray();
      }
    } finally {
      connection.disconnect();
    }
  }

  private JsonNode parse(byte[] bytes) {
    try {
      JsonNode envelope = mapper.readTree(bytes);
      require(envelope != null && envelope.isObject()
          && "completed".equals(envelope.path("status").asText())
          && (envelope.path("error").isMissingNode() || envelope.path("error").isNull()));
      // Some successful Responses API envelopes include error: null.
      return parseCompleted(envelope);
    } catch (IOException | IllegalArgumentException | IllegalStateException e) {
      // Do not retain parser exceptions: they can embed user text or upstream payloads.
      throw failure(ReportGenerationException.Code.AI_INVALID_RESPONSE);
    }
  }

  private JsonNode parseCompleted(JsonNode envelope) throws IOException {
    JsonNode output = envelope.path("output");
    require(output.isArray());
    String text = null;
    for (JsonNode item : output) {
      if ("reasoning".equals(item.path("type").asText())) {
        continue;
      }
      require("message".equals(item.path("type").asText())
          && "assistant".equals(item.path("role").asText())
          && "completed".equals(item.path("status").asText())
          && item.path("content").isArray());
      for (JsonNode part : item.path("content")) {
        require("output_text".equals(part.path("type").asText()) && part.path("text").isTextual()
            && text == null);
        text = part.path("text").textValue();
      }
    }
    require(text != null);
    return mapper.readTree(text);
  }
  private static void fields(JsonNode node, String... expected) {
    require(node != null && node.isObject());
    Set<String> actual = new HashSet<>();
    node.fieldNames().forEachRemaining(actual::add);
    require(actual.equals(new HashSet<>(Arrays.asList(expected))));
  }

  private static void require(boolean valid) {
    if (!valid) {
      throw new IllegalStateException("Invalid report response");
    }
  }

  private static ReportGenerationException failure(ReportGenerationException.Code code) {
    return new ReportGenerationException(code, "OpenAI report request failed: " + code);
  }
}


