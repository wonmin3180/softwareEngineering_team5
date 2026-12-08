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
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.mybatis.jpetstore.ai.StubAiClient;
import org.mybatis.jpetstore.dto.GeneratedQuestion;
import org.mybatis.jpetstore.dto.PreviousTurn;
import org.mybatis.jpetstore.dto.QuestionGenerationRequest;

class AiQuestionServiceTest {

  @Test
  void keepsThePetNameOutOfTheQuestionBody() {
    AiQuestionService service = new AiQuestionService(new StubAiClient());

    GeneratedQuestion result = service.generateQuestion(request(1));

    assertEquals("choice", result.getAnswerType());
    assertFalse(result.getQuestionText().contains("콩이"));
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
  void eachDayHasThreeDistinctBranchesAndThreeTextTurns() {
    AiQuestionService service = new AiQuestionService(new StubAiClient());
    QuestionGenerationRequest input = request(1);
    input.setTotalDays(7);
    input.setCategoryId("CATS");
    Set<String> openings = new HashSet<>();
    for (int day = 1; day <= 7; day++) {
      input.setDayNumber(day);
      input.setQuestionNumber(1);
      GeneratedQuestion opening = service.generateQuestion(input);
      assertTrue(openings.add(opening.getQuestionText()));
      assertEquals(3, opening.getOptions().size());
      Set<String> responses = new HashSet<>();
      input.setQuestionNumber(2);
      PreviousTurn choice = turn(day, 1, "");
      input.getPreviousTurns().add(choice);
      for (String option : opening.getOptions()) {
        choice.setAnswerText(option);
        GeneratedQuestion reply = service.generateQuestion(input);
        assertTrue(responses.add(reply.getQuestionText()));
        assertFalse(reply.getQuestionText().contains(option));
      }
      for (int number = 2; number <= 4; number++) {
        input.setQuestionNumber(number);
        GeneratedQuestion followUp = service.generateQuestion(input);
        assertEquals("text", followUp.getAnswerType());
        assertTrue(followUp.getOptions().isEmpty());
        input.getPreviousTurns().add(turn(day, number, "곁에서 기다릴게"));
      }
    }
  }

  @Test
  void tigerSharkUsesHomeSimulationForAllSevenDays() {
    AiQuestionService service = new AiQuestionService(new StubAiClient());
    QuestionGenerationRequest input = request(1);
    input.setTotalDays(7);
    input.setCategoryId("FISH");
    input.setCareMaterials(new CareMaterialCatalog().forProduct("FI-SW-02", "FISH"));
    input.setHasExistingPet(true);
    input.setExistingPetType("고양이");
    input.setAbsenceRange("7.5");
    String[] themes = { "타이거샤크", "일상", "위치", "봄", "여름", "가을", "겨울" };
    for (int day = 1; day <= 7; day++) {
      input.setDayNumber(day);
      input.setQuestionNumber(1);
      GeneratedQuestion opening = service.generateQuestion(input);
      assertTrue(opening.getQuestionText().contains(themes[day - 1]), opening.getQuestionText());
      if (day == 1) {
        assertFalse(opening.getQuestionText().contains("콩이"));
        assertTrue(opening.getQuestionText().contains("가상의 집"));
        assertFalse(opening.getQuestionText().contains("관찰센터"));
      }
      assertEquals(3, opening.getOptions().size());
      input.setQuestionNumber(2);
      PreviousTurn choice = turn(day, 1, "");
      input.getPreviousTurns().add(choice);
      Set<String> replies = new HashSet<>();
      for (String option : opening.getOptions()) {
        choice.setAnswerText(option);
        assertTrue(replies.add(service.generateQuestion(input).getQuestionText()));
      }
      for (int number = 2; number <= 4; number++) {
        input.setQuestionNumber(number);
        GeneratedQuestion question = service.generateQuestion(input);
        assertEquals("text", question.getAnswerType());
        assertTrue(question.getOptions().isEmpty());
        assertFalse(question.getQuestionText().matches(".*(관찰센터|해설사|영상실|직접 만져|손으로 먹이).*"), question.getQuestionText());
        input.getPreviousTurns().add(turn(day, number, "그림을 그릴게"));
      }
    }
    input.setDayNumber(1);
    input.setQuestionNumber(1);
    input.setCareMaterials(new CareMaterialCatalog().forProduct("FI-FW-02", "FISH"));
    assertTrue(service.generateQuestion(input).getQuestionText().contains("지느러미"));
  }

  @Test
  void speciesHousematesAndActualCostsChangeTheScene() {
    AiQuestionService service = new AiQuestionService(new StubAiClient());
    QuestionGenerationRequest input = request(1);
    input.setCategoryId("FISH");
    GeneratedQuestion first = service.generateQuestion(input);
    assertTrue(first.getQuestionText().contains("지느러미"));
    assertFalse(first.getOptions().toString().contains("이동장"));
    input.setQuestionNumber(3);
    input.setHasExistingPet(true);
    input.setExistingPetType("고양이");
    assertTrue(service.generateQuestion(input).getQuestionText().contains("고양이"));

    input.setDayNumber(2);
    input.setQuestionNumber(1);
    input.setAbsenceRange("7.5");
    assertTrue(service.generateQuestion(input).getQuestionText().contains("7.5시간"));

    input.setDayNumber(3);
    input.setQuestionNumber(4);
    PreviousTurn recent = turn(3, 3, "오늘 모습을 기록할게");
    input.setPreviousTurns(Arrays.asList(turn(2, 3, "구매할게"), recent));
    assertFalse(service.generateQuestion(input).getQuestionText().contains("100000"));
    recent.setAnswerText("병원에 갈게");
    assertTrue(service.generateQuestion(input).getQuestionText().contains("100000"));
    recent.setAnswerText("새로 주문 안 할게");
    assertFalse(service.generateQuestion(input).getQuestionText().contains("100000"));
  }

  private PreviousTurn turn(int day, int number, String answer) {
    PreviousTurn turn = new PreviousTurn();
    turn.setDayNumber(day);
    turn.setQuestionNumber(number);
    turn.setAnswerText(answer);
    return turn;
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
