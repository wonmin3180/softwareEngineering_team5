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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mybatis.jpetstore.dto.GeneratedReport;
import org.mybatis.jpetstore.dto.PreviousTurn;
import org.mybatis.jpetstore.dto.ReportGenerationContext;
import org.springframework.transaction.support.TransactionSynchronizationManager;

class OpenAiReportClientTest {
  private final ObjectMapper mapper = new ObjectMapper();
  private HttpURLConnection connection;
  private OpenAiReportClient.ConnectionFactory factory;
  private ByteArrayOutputStream sent;
  private byte[] responseBody = new byte[0];
  private int responseStatus = 200;
  private Map<String, String> env;
  private ReportGenerationContext context;
  private final String valid = "{\"preparedPoints\":[{\"description\":\"준비했습니다\","
      + "\"checkQuestion\":null,\"evidenceQuestionIds\":[101]}],\"improvementPoints\":[]}";

  @BeforeEach
  void setup() throws Exception {
    connection = mock(HttpURLConnection.class);
    factory = mock(OpenAiReportClient.ConnectionFactory.class);
    when(factory.open()).thenReturn(connection);
    sent = new ByteArrayOutputStream();
    when(connection.getOutputStream()).thenReturn(sent);
    // The transport can still be disconnecting on a worker when the next example begins.
    // Configure the mock once and only change the example data between calls.
    when(connection.getResponseCode()).thenAnswer(invocation -> responseStatus);
    when(connection.getInputStream()).thenAnswer(invocation -> new ByteArrayInputStream(responseBody));
    env = new HashMap<>();
    env.put("REPORT_OPENAI_ENABLED", "true");
    env.put("OPENAI_API_KEY", "offline-secret");
    env.put("REPORT_OPENAI_MODEL", "offline-model");
    context = new ReportGenerationContext();
    context.setExperienceId(1L);
    context.setItemId("EST-1");
    context.setAnimalName("테스트");
    context.setPetName("테스트");
    context.setTotalDays(3);
    context.setMonthlyBudget(100000);
    context.setAbsenceRange("TEST");
    context.setHasExistingPet(false);
    for (int i = 0; i < 12; i++) {
      PreviousTurn turn = new PreviousTurn();
      turn.setQuestionId(101L + i);
      turn.setDayNumber(i / 4 + 1);
      turn.setQuestionNumber(i % 4 + 1);
      turn.setQuestionText("준비?");
      turn.setAnswerText("준비합니다");
      turn.setAnswerType("text");
      context.getTurns().add(turn);
    }
  }

  private OpenAiReportClient client() {
    return new OpenAiReportClient(OpenAiReportConfig.fromEnvironment(env), factory);
  }

  private String envelope(String json) {
    ObjectNode root = mapper.createObjectNode().put("status", "completed");
    root.putNull("error");
    ObjectNode message = root.putArray("output").addObject();
    message.put("type", "message").put("role", "assistant").put("status", "completed");
    message.putArray("content").addObject().put("type", "output_text").put("text", json);
    return root.toString();
  }

  private void respond(String text) {
    responseBody = text.getBytes(StandardCharsets.UTF_8);
  }

  private void fails(ReportGenerationException.Code code) {
    ReportGenerationException error = assertThrows(ReportGenerationException.class,
        () -> client().generateReport(context));
    assertEquals(code, error.getCode());
    assertNull(error.getCause());
    assertFalse(error.getMessage().contains("offline-secret"));
  }

  @Test
  void postsUtf8StructuredRequestAndReturnsValidatedReport() throws Exception {
    respond(envelope(valid));
    assertEquals("준비했습니다", client().generateReport(context).getPreparedPoints().get(0).getDescription());
    verify(connection).setRequestMethod("POST");
    verify(connection).setInstanceFollowRedirects(false);
    verify(connection).setConnectTimeout(5000);
    verify(connection).setReadTimeout(60000);
    verify(connection).setRequestProperty("Authorization", "Bearer offline-secret");
    verify(connection).setFixedLengthStreamingMode(sent.size());
    assertFalse(mapper.readTree(sent.toByteArray()).path("store").asBoolean());
    assertTrue(mapper.readTree(sent.toByteArray()).at("/text/format/strict").asBoolean());
    assertFalse(new String(sent.toByteArray(), StandardCharsets.UTF_8).contains("offline-secret"));
    verify(factory, times(1)).open();
    verify(connection, atLeastOnce()).disconnect();
  }

  @Test
  void resolvesPersonalReferencesWithoutSendingTheNameOrChangingEvidence() throws Exception {
    context.setCategoryId("CATS");
    context.setPetName("구름");
    context.setAnimalName("Persian");
    context.getTurns().get(0).setAnswerText("고양이와 함께 쉬고 싶어");
    respond(envelope("{\"preparedPoints\":[{\"description\":\"고양이와 함께 쉴 자리를 골랐어요.\","
        + "\"checkQuestion\":null,\"evidenceQuestionIds\":[101]}],"
        + "\"improvementPoints\":[{\"description\":\"[[PET_NAME]]의 자리가 좁아요.\","
        + "\"checkQuestion\":\"[[PET_NAME]]와 함께 쉴 곳은 어디인가요?\",\"evidenceQuestionIds\":[102]}]}"));
    GeneratedReport report = client().generateReport(context);
    assertEquals("구름과 함께 쉴 자리를 골랐어요.", report.getPreparedPoints().get(0).getDescription());
    assertNull(report.getPreparedPoints().get(0).getCheckQuestion());
    assertEquals("구름의 자리가 좁아요.", report.getImprovementPoints().get(0).getDescription());
    assertEquals("구름과 함께 쉴 곳은 어디인가요?", report.getImprovementPoints().get(0).getCheckQuestion());
    assertEquals(Long.valueOf(102), report.getImprovementPoints().get(0).getEvidenceQuestionIds().get(0));
    assertEquals("고양이와 함께 쉬고 싶어", context.getTurns().get(0).getAnswerText());
    assertFalse(new String(sent.toByteArray(), StandardCharsets.UTF_8).contains("구름"));
  }

  @Test
  void missingPreparedItemsUseOnlyRecordedChoicesAndKeepTheModelsFollowUp() throws Exception {
    context.getTurns().get(4).setAnswerType("choice");
    context.getTurns().get(4).setAnswerText("가족에게 저녁 돌봄을 부탁할게");
    respond(envelope("{\"preparedPoints\":[],\"improvementPoints\":[{\"description\":\"저녁 일과를 정리해 보세요.\","
        + "\"checkQuestion\":\"누구에게 연락할까요?\",\"evidenceQuestionIds\":[106]}]}"));
    GeneratedReport report = client().generateReport(context);
    assertEquals(1, report.getPreparedPoints().size());
    assertEquals(java.util.Collections.singletonList(105L), report.getPreparedPoints().get(0).getEvidenceQuestionIds());
    assertTrue(report.getPreparedPoints().get(0).getDescription().contains("귀가"));
    assertEquals("누구에게 연락할까요?", report.getImprovementPoints().get(0).getCheckQuestion());
    verify(factory, times(1)).open();
  }

  @Test
  void keepsHousematesAndSpeciesInformationSeparateFromTheNamedAnimal() {
    context.setPetName("두부");
    context.setCategoryId("CATS");
    context.setHasExistingPet(true);
    context.setExistingPetType("고양이");
    respond(envelope(valid.replace("준비했습니다", "고양이와 함께 살던 집에 [[PET_NAME]]가 왔어요. 고양이의 특성을 고려했어요.")));
    assertEquals("고양이와 함께 살던 집에 두부가 왔어요. 고양이의 특성을 고려했어요.",
        client().generateReport(context).getPreparedPoints().get(0).getDescription());
  }

  @Test
  void disabledIncompleteAndTransactionalCallsNeverOpenConnection() {
    env.put("REPORT_OPENAI_ENABLED", "false");
    assertThrows(IllegalStateException.class, () -> client().generateReport(context));
    env.put("REPORT_OPENAI_ENABLED", "true");
    TransactionSynchronizationManager.setActualTransactionActive(true);
    try {
      assertThrows(IllegalStateException.class, () -> client().generateReport(context));
    } finally {
      TransactionSynchronizationManager.clear();
    }
    context.getTurns().clear();
    assertThrows(IllegalArgumentException.class, () -> client().generateReport(context));
    verifyNoInteractions(factory, connection);
  }

  @Test
  void httpFailuresAndRedirectsAreNotRetriedOrParsed() throws Exception {
    for (int status : new int[] { 301, 401, 429, 500, 503 }) {
      responseStatus = status;
      fails(ReportGenerationException.Code.AI_UNAVAILABLE);
    }
    verify(factory, times(5)).open();
    verify(connection, never()).getInputStream();
    verify(connection, never()).getErrorStream();
  }

  @Test
  void mapsSocketAndConnectionErrorsWithoutSensitiveCauses() throws Exception {
    when(connection.getOutputStream()).thenThrow(new SocketTimeoutException("offline-secret"));
    fails(ReportGenerationException.Code.AI_TIMEOUT);
    when(factory.open()).thenThrow(new IOException("offline-secret"));
    fails(ReportGenerationException.Code.AI_UNAVAILABLE);
  }

  @Test
  void deadlineCancelsSlowTransport() throws Exception {
    env.put("REPORT_OPENAI_CONNECT_TIMEOUT_MS", "50");
    env.put("REPORT_OPENAI_REQUEST_TIMEOUT_MS", "100");
    CountDownLatch stopped = new CountDownLatch(1);
    when(connection.getResponseCode()).thenAnswer(invocation -> {
      try {
        new CountDownLatch(1).await();
        return 200;
      } finally {
        stopped.countDown();
      }
    });
    assertTimeoutPreemptively(java.time.Duration.ofSeconds(3), () -> fails(ReportGenerationException.Code.AI_TIMEOUT));
    assertTrue(stopped.await(2, TimeUnit.SECONDS));
    verify(factory, times(1)).open();
  }

  @Test
  void preservesCallerInterrupt() throws Exception {
    when(connection.getResponseCode()).thenAnswer(invocation -> {
      new CountDownLatch(1).await();
      return 200;
    });
    Thread.currentThread().interrupt();
    try {
      fails(ReportGenerationException.Code.AI_UNAVAILABLE);
      assertTrue(Thread.currentThread().isInterrupted());
    } finally {
      Thread.interrupted();
    }
  }

  @Test
  void rejectsRefusalIncompleteMissingAndMalformedEnvelopes() throws Exception {
    for (String body : new String[] { "", "null", "{}", envelope(valid) + "{}",
        envelope(valid).replace("\"status\":\"completed\"", "\"status\":\"incomplete\""),
        envelope(valid).replace("output_text", "refusal"), envelope(valid).replace("\"assistant\"", "\"user\""),
        "{\"status\":\"completed\",\"output\":[]}", envelope(valid).replace("\"error\":null", "\"error\":{}") }) {
      respond(body);
      fails(ReportGenerationException.Code.AI_INVALID_RESPONSE);
    }
  }

  @Test
  void rejectsInvalidSchemaAndEvidenceInsteadOfCoercingTypes() throws Exception {
    for (String body : new String[] { valid + "{}", valid.replace("\"checkQuestion\":null,", ""),
        valid.replace("\"description\":", "\"extra\":1,\"description\":"), valid.replace("[101]", "[999]"),
        valid.replace("[101]", "[101,101]"), valid.replace("[101]", "[\"101\"]"), valid.replace("[101]", "[101.0]"),
        valid.replace("[101]", "[9223372036854775808]"), valid.replace("[101]", "[]"), valid.replace("준비했습니다", " "),
        valid.replace("\"preparedPoints\":", "\"preparedPoints\":[],\"preparedPoints\":"),
        "{\"preparedPoints\":[],\"improvementPoints\":[]}", "{\"preparedPoints\":null,\"improvementPoints\":[]}" }) {
      respond(envelope(body));
      fails(ReportGenerationException.Code.AI_INVALID_RESPONSE);
    }
  }

  @Test
  void rejectsOversizeResponse() throws Exception {
    responseBody = new byte[OpenAiReportClient.MAX_RESPONSE_BYTES + 1];
    fails(ReportGenerationException.Code.AI_INVALID_RESPONSE);
  }

  @Test
  void acceptsReasoningItemButRejectsMultipleTexts() throws Exception {
    ObjectNode root = (ObjectNode) mapper.readTree(envelope(valid));
    ((com.fasterxml.jackson.databind.node.ArrayNode) root.path("output")).addObject().put("type", "reasoning");
    respond(root.toString());
    assertEquals(1, client().generateReport(context).getPreparedPoints().size());
    ((com.fasterxml.jackson.databind.node.ArrayNode) root.at("/output/0/content")).addObject()
        .put("type", "output_text").put("text", valid);
    respond(root.toString());
    fails(ReportGenerationException.Code.AI_INVALID_RESPONSE);
  }
}
