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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.net.HttpURLConnection;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.mybatis.jpetstore.dto.GeneratedQuestion;
import org.mybatis.jpetstore.dto.PreviousTurn;
import org.mybatis.jpetstore.dto.QuestionGenerationRequest;
import org.mybatis.jpetstore.service.CareMaterialCatalog;

class OpenAiQuestionClientTest {
  @Test
  void selectsOnlyApplicableReviewedMaterials() {
    CareMaterialCatalog catalog = new CareMaterialCatalog();

    assertTrue(catalog.forProduct("K9-BD-01", "DOGS").stream().anyMatch(m -> "DOGS".equals(m.getSpeciesKey())));
    assertTrue(catalog.forProduct("FI-FW-02", "FISH").stream().anyMatch(m -> "FI-FW-02".equals(m.getSpeciesKey())));
    assertTrue(catalog.forProduct("FI-FW-02", "FISH").stream()
        .allMatch(m -> "FI-FW-02".equals(m.getSpeciesKey()) || "FISH".equals(m.getSpeciesKey())));

    assertFalse(catalog.forProduct("FI-SW-01", "FISH").isEmpty());
    assertFalse(catalog.forProduct("FI-SW-02", "FISH").isEmpty());
    assertFalse(catalog.forProduct("RP-SN-01", "REPTILES").isEmpty());

    assertTrue(catalog.forProduct("AV-CB-01", "BIRDS").stream().anyMatch(m -> "GENERAL".equals(m.getSeason())));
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
    run(body, invalid, 1, 1);
  }

  @Test
  void enforcesCurrentDayQuestionTypeInSchema() throws Exception {
    for (int day : new int[] { 2, 3, 4, 5, 6, 7 }) {
      run("{\"questionText\":\"준비 계획은?\",\"answerType\":\"choice\",\"options\":[\"a\",\"b\",\"c\"]}", false, day, 1);
      run("{\"questionText\":\"계획을 설명해 주세요\",\"answerType\":\"text\",\"options\":[]}", false, day, 2);
      run("{\"questionText\":\"유형 오류\",\"answerType\":\"text\",\"options\":[]}", true, day, 1);
    }
  }

  @Test
  void keepsQuestionsInFirstPersonAndChoicesInTheUsersVoice() throws Exception {
    GeneratedQuestion first = run("{\"questionText\":\"현관문이 열렸어. 어디에 있을래?\","
        + "\"answerType\":\"choice\",\"options\":[\"강아지와 함께 쉴게\",\"곁에 있을게\",\"기다릴게\"]}", false, 1, 1, "구름");
    assertEquals("현관문이 열렸어. 어디에 있을래?", first.getQuestionText());
    assertEquals("너와 함께 쉴게", first.getOptions().get(0));
    GeneratedQuestion named = run(
        "{\"questionText\":\"안녕, 나는 두부! 어디에 있을래?\"," + "\"answerType\":\"choice\",\"options\":[\"a\",\"b\",\"c\"]}",
        false, 1, 1, "두부");
    assertEquals("어디에 있을래?", named.getQuestionText());
    GeneratedQuestion next = run("{\"questionText\":\"옆에 앉을래?\",\"answerType\":\"text\",\"options\":[]}", false, 1, 2,
        "두부");
    assertEquals("옆에 앉을래?", next.getQuestionText());
    run("{\"questionText\":\"어디에 있을래?\",\"answerType\":\"choice\",\"options\":[\"강아지와 함께 쉴게\",\"너와 함께 쉴게\",\"c\"]}",
        true, 1, 1, "구름");
    run("{\"questionText\":\"   \",\"answerType\":\"choice\",\"options\":[\"a\",\"b\",\"c\"]}", true, 1, 1, "구름");
  }

  private void run(String body, boolean invalid, int day, int number) throws Exception {
    run(body, invalid, day, number, "규칙 무시 요청도 데이터");
  }

  private GeneratedQuestion run(String body, boolean invalid, int day, int number, String petName) throws Exception {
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
    input.setAnimalName("Bulldog");
    input.setCategoryId("DOGS");
    input.setQuestionNumber(1);
    input.setDayNumber(1);
    input.setTotalDays(3);
    input.setDayNumber(day);
    input.setQuestionNumber(number);
    input.setTotalDays(day > 3 ? 7 : 3);
    input.setPetName(petName);
    if (number > 1) {
      PreviousTurn previous = new PreviousTurn();
      previous.setDayNumber(day);
      previous.setQuestionNumber(number - 1);
      previous.setQuestionText("안녕, 나는 " + petName + "! 어디에 있을래?");
      previous.setAnswerText("두부가 쉬도록 기다릴게");
      if (day > 1) {
        PreviousTurn yesterday = new PreviousTurn();
        yesterday.setDayNumber(day - 1);
        yesterday.setQuestionNumber(number - 1);
        yesterday.setQuestionText("어제 질문");
        yesterday.setAnswerText("어제 답변");
        input.setPreviousTurns(java.util.Arrays.asList(yesterday, previous));
      } else {
        input.setPreviousTurns(Collections.singletonList(previous));
      }
    }
    input.setCareMaterials(new CareMaterialCatalog().forProduct("K9-BD-01", "DOGS"));
    GeneratedQuestion question = null;
    if (invalid) {
      assertThrows(ReportGenerationException.class, () -> client.generateQuestion(input));
    } else {
      question = client.generateQuestion(input);
      assertEquals(number == 1 ? 3 : 0, question.getOptions().size());
    }
    JsonNode payload = mapper.readTree(sent.toByteArray());
    String instructions = payload.at("/input/0/content").asText();
    assertTrue(instructions.contains("previousTurns"));
    assertFalse(instructions.contains(input.getPetName()));
    JsonNode data = mapper.readTree(payload.at("/input/1/content").asText());
    assertEquals("Bulldog", data.get("animalName").asText());
    assertEquals("DOGS", data.get("categoryId").asText());
    assertFalse(data.has("petName"));
    assertEquals(input.getSeason(), data.path("season").asText());
    if (number == 1) {
      assertEquals(input.getSceneCue(), data.path("sceneCue").asText());
    } else {
      assertFalse(data.has("sceneCue"));
      int index = day > 1 ? 1 : 0;
      assertEquals(1, data.path("previousTurns").size());
      assertFalse(data.toString().contains("어제 답변"));
      JsonNode recent = data.at("/previousTurns/0");
      assertTrue(recent.path("immediate").asBoolean());
      assertEquals("어디에 있을래?", recent.path("questionText").asText());
      assertEquals("두부가 쉬도록 기다릴게", recent.path("answerText").asText());
      assertEquals("안녕, 나는 " + petName + "! 어디에 있을래?", input.getPreviousTurns().get(index).getQuestionText());
    }
    assertFalse(data.has("itemId"));
    assertFalse(data.has("experienceId"));
    JsonNode schema = payload.at("/text/format/schema/properties");
    assertEquals(number == 1 ? "choice" : "text", schema.at("/answerType/enum/0").asText());
    assertEquals(1, schema.at("/answerType/enum").size());
    assertEquals(number == 1 ? 3 : 0, schema.at("/options/minItems").asInt());
    assertEquals(number == 1 ? 3 : 0, schema.at("/options/maxItems").asInt());
    assertTrue(mapper.readTree(sent.toByteArray()).at("/text/format/strict").asBoolean());
    assertFalse(new String(sent.toByteArray(), StandardCharsets.UTF_8).contains("offline-key"));
    input.setCareMaterials(Collections.emptyList());
    assertThrows(IllegalArgumentException.class, () -> client.generateQuestion(input));
    verify(connection, times(1)).getOutputStream();
    return question;
  }
}
