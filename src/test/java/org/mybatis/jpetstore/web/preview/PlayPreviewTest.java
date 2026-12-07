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
package org.mybatis.jpetstore.web.preview;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;
import org.mybatis.jpetstore.dto.PreviousTurn;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class PlayPreviewTest {
  private final PlayPreview preview = new PlayPreview();

  private final AtomicLong clock = new AtomicLong();

  // Inspect each settled screen without sleeping; immediate reads use getAt instead.
  private MockHttpServletRequest view() throws Exception {
    return getAt(clock.addAndGet(2000));
  }

  private MockHttpServletRequest getAt(long now) throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest("GET", "/experience/preview.jsp");
    preview.handleAt(request, new MockHttpServletResponse(), now);
    return request;
  }

  private MockHttpServletResponse post(String id, String name, String value) throws Exception {
    return post(id, name, value, false);
  }

  private MockHttpServletResponse post(String id, String name, String value, boolean failNext) throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest("POST", "/experience/preview.jsp");
    request.addHeader("Accept", "text/plain");
    request.addParameter("questionId", id);
    request.addParameter(name, value);
    if (failNext)
      request.addParameter("failNext", "1");
    MockHttpServletResponse response = new MockHttpServletResponse();
    preview.handleAt(request, response, clock.get());
    return response;
  }

  private String currentId() throws Exception {
    return (String) view().getAttribute("questionId");
  }

  @Test
  void concurrentSubmitsAndDelayedRetriesAdvanceOnlyOnce() throws Exception {
    MockHttpServletRequest screen = view();
    String first = (String) screen.getAttribute("questionId");
    String answer = ((List<?>) screen.getAttribute("options")).get(0).toString();
    Callable<Integer> save = () -> post(first, "answer", answer).getStatus();
    ExecutorService executor = Executors.newFixedThreadPool(2);
    try {
      for (Future<Integer> status : executor.invokeAll(Arrays.asList(save, save))) {
        assertThat(status.get()).isEqualTo(303);
      }
    } finally {
      executor.shutdownNow();
    }
    MockHttpServletRequest second = view();
    assertThat(second.getAttribute("questionNumber")).isEqualTo(2);
    assertThat(preview.reportTurns()).extracting(PreviousTurn::getAnswerText).containsExactly(answer);
    assertThat(second.getAttribute("questionText").toString()).doesNotContain(answer).endsWith("?");
    assertThat(post((String) second.getAttribute("questionId"), "answer", "  ").getStatus()).isEqualTo(422);
    assertThat(currentId()).isEqualTo(second.getAttribute("questionId"));
    assertThat(save.call()).isEqualTo(303);
    assertThat(view().getAttribute("questionNumber")).isEqualTo(2);
  }

  @Test
  void completesWithFourAnswersAndOldFormsCannotModifyRestartedDay() throws Exception {
    String original = currentId();
    String choice = ((List<?>) view().getAttribute("options")).get(2).toString();
    List<String> answers = Arrays.asList(choice, "담요를 준비할게", "조금 떨어져서 기다릴게", "숨을 상자");
    List<String> questions = new ArrayList<>();
    for (String answer : answers) {
      questions.add((String) view().getAttribute("questionText"));
      assertThat(post(currentId(), "answer", answer).getStatus()).isEqualTo(303);
    }
    MockHttpServletRequest complete = view();
    assertThat(complete.getAttribute("dayComplete")).isEqualTo(true);
    assertThat(complete.getAttribute("dayAnswers")).isEqualTo(preview.reportTurns());
    assertThat(preview.reportTurns()).extracting(PreviousTurn::getQuestionText).containsExactlyElementsOf(questions);
    assertThat(preview.reportTurns()).extracting(PreviousTurn::getAnswerText).containsExactlyElementsOf(answers);
    assertThat(preview.reportTurns()).extracting(PreviousTurn::getAnswerType).containsExactly("choice", "text", "text",
        "text");
    post((String) complete.getAttribute("questionId"), "action", "restart");
    post(original, "answer", answers.get(0));
    assertThat(currentId()).isNotEqualTo(original);
    assertThat(preview.reportTurns()).isEmpty();
    assertThat(view().getAttribute("questionNumber")).isEqualTo(1);
  }

  @Test
  void bothDurationsReachReportOnlyAfterAllAnswers() throws Exception {
    for (int duration : Arrays.asList(3, 7)) {
      if (duration == 7) {
        post(currentId(), "action", "changeDuration");
      }
      for (int day = 1; day <= duration; day++) {
        for (int number = 1; number <= 4; number++) {
          MockHttpServletRequest question = view();
          assertThat(question.getAttribute("currentDay")).isEqualTo(day);
          assertThat(question.getAttribute("questionNumber")).isEqualTo(number);
          assertThat(question.getAttribute("reportStage")).isEqualTo(false);
          String id = currentId();
          post(id, "action", "nextDay");
          assertThat(currentId()).isEqualTo(id);
          List<?> options = (List<?>) question.getAttribute("options");
          post(id, "answer", options.isEmpty() ? "미리 준비할게" : options.get(0).toString());
        }
        MockHttpServletRequest end = view();
        assertThat(end.getAttribute("dayComplete")).isEqualTo(true);
        assertThat((List<?>) end.getAttribute("dayAnswers")).hasSize(4);
        assertThat(end.getAttribute("savedCount")).isEqualTo(day * 4);
        assertThat(end.getAttribute("reportStage")).isEqualTo(day == duration);
        String boundary = currentId();
        post(boundary, "action", "nextDay");
        post(boundary, "action", "nextDay");
      }
      assertThat(view().getAttribute("reportStage")).isEqualTo(true);
      assertThat(view().getAttribute("currentDay")).isEqualTo(duration);
      post(currentId(), "action", "restart");
    }
  }

  @Test
  void extendingCompletedThreeDayExperienceKeepsAllAnswersInSevenDayReport() throws Exception {
    for (int day = 1; day <= 3; day++) {
      answerWholeDay();
      if (day < 3)
        post(currentId(), "action", "nextDay");
    }

    MockHttpServletRequest threeDayReport = view();
    assertThat(threeDayReport.getAttribute("savedCount")).isEqualTo(12);
    post((String) threeDayReport.getAttribute("questionId"), "action", "extend");

    for (int day = 4; day <= 7; day++) {
      MockHttpServletRequest firstQuestion = view();
      assertThat(firstQuestion.getAttribute("currentDay")).isEqualTo(day);
      answerWholeDay();
      if (day < 7)
        post(currentId(), "action", "nextDay");
    }

    assertThat(preview.totalDays()).isEqualTo(7);
    assertThat(preview.reportTurns()).hasSize(28);
    assertThat(view().getAttribute("savedCount")).isEqualTo(28);
  }

  private void answerWholeDay() throws Exception {
    for (int number = 1; number <= 4; number++) {
      MockHttpServletRequest question = view();
      List<?> options = (List<?>) question.getAttribute("options");
      post((String) question.getAttribute("questionId"), "answer",
          options.isEmpty() ? "미리 준비할게" : options.get(0).toString());
    }
  }

  @Test
  void generationFailureAndDuplicateRetryPreserveSubmittedAnswers() throws Exception {
    for (int step = 1; step <= 12; step++) {
      MockHttpServletRequest question = view();
      String id = (String) question.getAttribute("questionId");
      List<?> options = (List<?>) question.getAttribute("options");
      String answer = options.isEmpty() ? "준비할게" : options.get(0).toString();
      boolean simulate = step == 1 || step == 12;
      assertThat(post(id, "answer", answer, simulate).getStatus()).isEqualTo(303);
      if (simulate) {
        String stage = step == 1 ? "QUESTION" : "REPORT";
        assertThat(getAt(clock.get()).getAttribute("generationState")).isEqualTo(stage + "_PENDING");
        MockHttpServletRequest failed = view();
        assertThat(failed.getAttribute("generationState")).isEqualTo(stage + "_FAILED");
        String retryToken = (String) failed.getAttribute("questionId");
        post(id, "answer", answer);
        assertThat(view().getAttribute("questionId")).isEqualTo(retryToken);
        if (step == 12)
          assertThat(preview.position(clock.get())).isEqualTo("리포트 생성 재시도");
        post(retryToken, "action", "retry");
        post(retryToken, "action", "retry");
        assertThat(getAt(clock.get()).getAttribute("generationState")).isEqualTo(stage + "_PENDING");
        MockHttpServletRequest ready = view();
        assertThat(ready.getAttribute("generationState")).isNull();
        assertThat(ready.getAttribute("savedCount")).isEqualTo(step);
        if (step == 1) {
          assertThat(preview.reportTurns()).extracting(PreviousTurn::getAnswerText).containsExactly(answer);
          assertThat(ready.getAttribute("questionText")).isEqualTo(failed.getAttribute("questionText"));
        }
      }
      if (step == 4 || step == 8) {
        assertThat(preview.position(clock.get())).contains("다음 날로");
        post(currentId(), "action", "nextDay");
      }
    }
    assertThat(preview.position(clock.get())).isNull();
    assertThat(view().getAttribute("reportStage")).isEqualTo(true);
  }

  @Test
  void resumeRestoresUnansweredFirstTextQuestionAndIgnoresOldChoiceSubmission() throws Exception {
    String oldChoice = currentId();
    String oldAnswer = ((List<?>) view().getAttribute("options")).get(0).toString();
    MockHttpServletRequest first = new MockHttpServletRequest("GET", "/experience/preview.jsp");
    first.addParameter("type", "text");
    preview.handleAt(first, new MockHttpServletResponse(), clock.get());
    assertThat(view().getAttribute("answerType")).isEqualTo("text");
    assertThat(view().getAttribute("questionText")).isEqualTo(first.getAttribute("questionText"));
    post(oldChoice, "answer", oldAnswer);
    assertThat(view().getAttribute("savedCount")).isEqualTo(0);
    post(currentId(), "answer", "담요를 준비할게");
    assertThat(view().getAttribute("questionNumber")).isEqualTo(2);
  }
}
