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
package org.mybatis.jpetstore.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.mybatis.jpetstore.ai.StubAiClient;
import org.mybatis.jpetstore.dto.GeneratedQuestion;
import org.mybatis.jpetstore.dto.QuestionGenerationRequest;

class AiQuestionServiceTest {

  @Test
  void returnsChoiceQuestionWithRequestedPetName() {
    AiQuestionService service = new AiQuestionService(new StubAiClient());

    GeneratedQuestion result = service.generateQuestion(request(1));

    assertEquals("choice", result.getAnswerType());
    assertTrue(result.getQuestionText().contains("콩이"));
    assertFalse(result.getOptions().isEmpty());
  }

  @Test
  void returnsTextQuestionWithoutOptions() {
    AiQuestionService service = new AiQuestionService(new StubAiClient());

    GeneratedQuestion result = service.generateQuestion(request(2));

    assertEquals("text", result.getAnswerType());
    assertTrue(result.getOptions().isEmpty());
  }

  @Test
  void rejectsInvalidPositionBeforeCallingAi() {
    AiQuestionService service = new AiQuestionService(input -> {
      fail("잘못된 요청으로 AI를 호출하면 안 됩니다.");
      return null;
    });

    QuestionGenerationRequest input = request(1);
    input.setDayNumber(4);

    assertThrows(IllegalArgumentException.class, () -> service.generateQuestion(input));
  }

  @Test
  void rejectsBlankGeneratedQuestion() {
    AiQuestionService service = new AiQuestionService(input -> generatedQuestion(" ", "text"));

    assertThrows(IllegalStateException.class, () -> service.generateQuestion(request(1)));
  }

  @Test
  void rejectsUnsupportedAnswerType() {
    AiQuestionService service = new AiQuestionService(input -> generatedQuestion("무엇을 해줄 거야?", "unknown"));

    assertThrows(IllegalStateException.class, () -> service.generateQuestion(request(1)));
  }

  @Test
  void rejectsChoiceQuestionWithoutOptions() {
    AiQuestionService service = new AiQuestionService(input -> generatedQuestion("무엇을 해줄 거야?", "choice"));

    assertThrows(IllegalStateException.class, () -> service.generateQuestion(request(1)));
  }

  @Test
  void rejectsDuplicateOptionsIgnoringOuterSpaces() {
    GeneratedQuestion output = generatedQuestion("무엇을 해줄 거야?", "choice");
    output.setOptions(Arrays.asList("공간 준비", " 공간 준비 "));

    AiQuestionService service = new AiQuestionService(input -> output);

    assertThrows(IllegalStateException.class, () -> service.generateQuestion(request(1)));
  }

  @Test
  void rejectsOptionsOnTextQuestion() {
    GeneratedQuestion output = generatedQuestion("어떻게 준비할 거야?", "text");
    output.setOptions(Arrays.asList("공간 준비"));

    AiQuestionService service = new AiQuestionService(input -> output);

    assertThrows(IllegalStateException.class, () -> service.generateQuestion(request(2)));
  }

  private QuestionGenerationRequest request(int questionNumber) {
    QuestionGenerationRequest request = new QuestionGenerationRequest();
    request.setExperienceId(1L);
    request.setItemId("EST-1");
    request.setTotalDays(3);
    request.setDayNumber(1);
    request.setQuestionNumber(questionNumber);
    request.setMonthlyBudget(100000);
    request.setAbsenceRange("TEST_RANGE");
    request.setHasExistingPet(false);
    request.setPetName("콩이");
    return request;
  }

  private GeneratedQuestion generatedQuestion(String text, String answerType) {
    GeneratedQuestion question = new GeneratedQuestion();
    question.setQuestionText(text);
    question.setAnswerType(answerType);
    return question;
  }
}
