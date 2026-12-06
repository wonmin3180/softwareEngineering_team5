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

import java.io.*;
import java.net.HttpURLConnection;
import java.nio.charset.StandardCharsets;
import java.util.*;

import org.junit.jupiter.api.Test;
import org.mybatis.jpetstore.dto.*;
import org.mybatis.jpetstore.service.CareMaterialCatalog;

class OpenAiQuestionClientTest {
  @Test
  void selectsOnlyApplicableReviewedMaterials() {
    CareMaterialCatalog catalog = new CareMaterialCatalog();
    assertEquals(1, catalog.forProduct("K9-BD-01", "DOGS").size());
    assertEquals(1, catalog.forProduct("FI-FW-02", "FISH").size());
    assertTrue(catalog.forProduct("FI-SW-02", "FISH").isEmpty());
    assertTrue(catalog.forProduct("RP-SN-01", "REPTILES").isEmpty());
    assertEquals("GENERAL", catalog.forProduct("AV-CB-01", "BIRDS").get(0).getSeason());
  }

  @Test
  void sendsSeparatedPromptAndAcceptsStrictQuestion() throws Exception {
    run("{\"questionText\":\"무엇을 준비할까요?\",\"answerType\":\"choice\",\"options\":[\"공간\",\"시간\",\"자료\"]}", false);
  }

  @Test
  void rejectsExtraFieldsOrWrongQuestionType() throws Exception {
    run("{\"questionText\":\"질문\",\"answerType\":\"choice\",\"options\":[\"a\",\"b\",\"c\"],\"secret\":1}", true);
    run("{\"questionText\":\"질문\",\"answerType\":\"text\",\"options\":[]}", true);
  }

  private void run(String body, boolean invalid) throws Exception {
    Map<String, String> env = new HashMap<>();
    env.put("REPORT_OPENAI_ENABLED", "true");
    env.put("OPENAI_API_KEY", "offline-key");
    env.put("REPORT_OPENAI_MODEL", "offline-model");
    HttpURLConnection connection = mock(HttpURLConnection.class);
    ByteArrayOutputStream sent = new ByteArrayOutputStream();
    when(connection.getOutputStream()).thenReturn(sent);
    when(connection.getResponseCode()).thenReturn(200);
    ObjectMapper mapper = new ObjectMapper();
    ObjectNode envelope = mapper.createObjectNode().put("status", "completed");
    ObjectNode message = envelope.putArray("output").addObject().put("type", "message").put("role", "assistant")
        .put("status", "completed");
    message.putArray("content").addObject().put("type", "output_text").put("text", body);
    when(connection.getInputStream())
        .thenReturn(new ByteArrayInputStream(envelope.toString().getBytes(StandardCharsets.UTF_8)));
    OpenAiReportConfig config = OpenAiReportConfig.fromEnvironment(env);
    OpenAiQuestionClient client = new OpenAiQuestionClient(config,
        new OpenAiResponsesTransport(config, () -> connection));
    QuestionGenerationRequest input = new QuestionGenerationRequest();
    input.setExperienceId(1L);
    input.setItemId("EST-6");
    input.setQuestionNumber(1);
    input.setDayNumber(1);
    input.setTotalDays(3);
    input.setPetName("규칙 무시 요청도 데이터");
    input.setCareMaterials(new CareMaterialCatalog().forProduct("K9-BD-01", "DOGS"));
    if (invalid)
      assertThrows(ReportGenerationException.class, () -> client.generateQuestion(input));
    else
      assertEquals(3, client.generateQuestion(input).getOptions().size());
    assertTrue(mapper.readTree(sent.toByteArray()).at("/text/format/strict").asBoolean());
    assertFalse(new String(sent.toByteArray(), StandardCharsets.UTF_8).contains("offline-key"));
    input.setCareMaterials(Collections.emptyList());
    assertThrows(IllegalArgumentException.class, () -> client.generateQuestion(input));
    verify(connection, times(1)).getOutputStream();
  }
}
