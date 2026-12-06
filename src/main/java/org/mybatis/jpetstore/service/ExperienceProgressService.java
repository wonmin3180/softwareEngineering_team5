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

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.mybatis.jpetstore.mapper.ExperienceMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ExperienceProgressService {

  private static final TypeReference<List<String>> OPTION_LIST = new TypeReference<List<String>>() {
  };

  private final ExperienceMapper experienceMapper;
  private final ObjectMapper objectMapper = new ObjectMapper();

  public ExperienceProgressService(ExperienceMapper experienceMapper) {
    this.experienceMapper = experienceMapper;
  }

  /**
   * 새로 저장했으면 true, 같은 답변의 재전송이면 false를 반환한다.
   */
  @Transactional
  public boolean saveAnswer(long experienceId, String userId, long questionId, String answer) {

    Map<String, Object> experience = requireOwned(experienceId, userId);
    Map<String, Object> question = requireQuestion(experienceId, questionId);

    String answerText = validateAnswer(question, answer);

    if (isSameSavedAnswer(questionId, answerText)) {
      return false;
    }

    int day = number(experience, "currentDay");
    int questionNumber = number(experience, "questionNumber");
    int totalDays = number(experience, "totalDays");

    if (!"AWAITING_ANSWER".equals(experience.get("status")) || number(question, "dayNumber") != day
        || number(question, "questionNumber") != questionNumber) {
      throw conflict("현재 답변할 질문이 아닙니다. 화면을 새로고침해 주세요.");
    }

    int nextQuestion = questionNumber;
    String nextStatus;

    if (questionNumber < 4) {
      nextQuestion = questionNumber + 1;
      nextStatus = "QUESTION_PENDING";
    } else if (day == 7 && totalDays == 7) {
      nextStatus = "REPORT_PENDING";
    } else {
      // 기본 3일차도 여기에서 멈추고 추가 체험 여부를 선택한다.
      nextStatus = "DAY_COMPLETE";
    }

    int updated = transition(experience, totalDays, day, nextQuestion, nextStatus);

    if (updated == 0) {
      // 동시에 처리된 동일 요청인지 다시 확인한다.
      if (isSameSavedAnswer(questionId, answerText)) {
        return false;
      }

      throw conflict("진행 상태가 변경됐습니다. 화면을 새로고침해 주세요.");
    }

    // 이 저장이 실패하면 앞의 상태 변경도 함께 롤백된다.
    if (experienceMapper.insertAnswer(questionId, answerText) != 1) {
      throw new IllegalStateException("답변을 저장하지 못했습니다.");
    }

    return true;
  }

  /**
   * 다음 날 이동 또는 3일차 완료 후 선택을 처리한다. 새로 반영했으면 true, 이미 처리한 요청이면 false를 반환한다.
   */
  @Transactional
  public boolean move(long experienceId, String userId, long questionId, String action) {

    Map<String, Object> experience = requireOwned(experienceId, userId);
    Map<String, Object> question = requireQuestion(experienceId, questionId);

    if (!"nextDay".equals(action) && !"extend".equals(action) && !"finish".equals(action)) {
      throw new IllegalArgumentException("지원하지 않는 요청입니다.");
    }

    int submittedDay = number(question, "dayNumber");

    if (number(question, "questionNumber") != 4) {
      throw conflict("해당 일차의 마지막 질문 ID가 필요합니다.");
    }

    requireCompletedAnswers(experienceId, submittedDay);

    if (alreadyMoved(experience, submittedDay, action)) {
      return false;
    }

    int currentDay = number(experience, "currentDay");
    int totalDays = number(experience, "totalDays");

    if (!"DAY_COMPLETE".equals(experience.get("status")) || currentDay != submittedDay
        || number(experience, "questionNumber") != 4) {
      throw conflict("현재 상태에서는 이 요청을 처리할 수 없습니다.");
    }

    int nextTotalDays = totalDays;
    int nextDay = currentDay;
    int nextQuestion = 4;
    String nextStatus;

    switch (action) {
      case "nextDay":
        // 3일차는 extend 또는 finish로만 처리한다.
        if (!isOrdinaryNextDay(currentDay) || currentDay >= totalDays) {
          throw conflict("다음 날로 이동할 수 없는 상태입니다.");
        }

        nextDay = currentDay + 1;
        nextQuestion = 1;
        nextStatus = "QUESTION_PENDING";
        break;

      case "extend":
        requireBasicThirdDay(currentDay, totalDays);

        nextTotalDays = 7;
        nextDay = 4;
        nextQuestion = 1;
        nextStatus = "QUESTION_PENDING";
        break;

      case "finish":
        requireBasicThirdDay(currentDay, totalDays);

        nextStatus = "REPORT_PENDING";
        break;

      default:
        throw new IllegalArgumentException("지원하지 않는 요청입니다.");
    }

    int updated = transition(experience, nextTotalDays, nextDay, nextQuestion, nextStatus);

    if (updated == 0) {
      Map<String, Object> latest = requireOwned(experienceId, userId);

      if (alreadyMoved(latest, submittedDay, action)) {
        return false;
      }

      throw conflict("다른 요청으로 진행 상태가 변경됐습니다. 화면을 새로고침해 주세요.");
    }

    return true;
  }

  private int transition(Map<String, Object> experience, int nextTotalDays, int nextDay, int nextQuestion,
      String nextStatus) {

    Map<String, Object> parameters = new HashMap<>();

    parameters.put("experienceId", experience.get("experienceId"));
    parameters.put("userId", experience.get("userId"));
    parameters.put("expectedTotalDays", experience.get("totalDays"));
    parameters.put("expectedDay", experience.get("currentDay"));
    parameters.put("expectedQuestion", experience.get("questionNumber"));
    parameters.put("expectedStatus", experience.get("status"));

    parameters.put("nextTotalDays", nextTotalDays);
    parameters.put("nextDay", nextDay);
    parameters.put("nextQuestion", nextQuestion);
    parameters.put("nextStatus", nextStatus);

    return experienceMapper.transitionProgress(parameters);
  }

  private boolean isSameSavedAnswer(long questionId, String answerText) {
    String savedAnswer = experienceMapper.findAnswer(questionId);

    if (savedAnswer == null) {
      return false;
    }

    if (!savedAnswer.equals(answerText)) {
      throw conflict("이미 저장된 답변은 변경할 수 없습니다.");
    }

    return true;
  }

  private boolean alreadyMoved(Map<String, Object> experience, int submittedDay, String action) {

    int currentDay = number(experience, "currentDay");
    int totalDays = number(experience, "totalDays");
    String status = (String) experience.get("status");

    switch (action) {
      case "nextDay":
        return isOrdinaryNextDay(submittedDay) && submittedDay < totalDays && currentDay > submittedDay;

      case "extend":
        return submittedDay == 3 && totalDays == 7 && currentDay >= 4;

      case "finish":
        return submittedDay == 3 && totalDays == 3 && currentDay == 3
            && ("REPORT_PENDING".equals(status) || "REPORT_FAILED".equals(status) || "COMPLETED".equals(status));

      default:
        return false;
    }
  }

  private boolean isOrdinaryNextDay(int day) {
    return day == 1 || day == 2 || day == 4 || day == 5 || day == 6;
  }

  private void requireBasicThirdDay(int day, int totalDays) {
    if (day != 3 || totalDays != 3) {
      throw conflict("기본 3일 체험 완료 상태에서만 선택할 수 있습니다.");
    }
  }

  private void requireCompletedAnswers(long experienceId, int day) {
    long count = experienceMapper.findAnsweredQuestions(experienceId).stream()
        .filter(answered -> number(answered, "dayNumber") == day).count();

    if (count != 4) {
      throw conflict("해당 일차의 답변 4개를 먼저 저장해야 합니다.");
    }
  }

  private String validateAnswer(Map<String, Object> question, String answer) {

    String value = answer == null ? "" : answer.trim();

    if (value.isEmpty() || value.length() > 2000) {
      throw new IllegalArgumentException("답변은 1~2000자로 입력해 주세요.");
    }

    String answerType = (String) question.get("answerType");

    if ("text".equals(answerType)) {
      return value;
    }

    if (!"choice".equals(answerType)) {
      throw new IllegalStateException("저장된 답변 유형이 올바르지 않습니다.");
    }

    String optionsJson = (String) question.get("optionsJson");
    if (optionsJson == null) {
      throw new IllegalStateException("저장된 선택지가 없습니다.");
    }

    try {
      List<String> options = objectMapper.readValue(optionsJson, OPTION_LIST);

      // 선택형 답변은 선택지 번호가 아니라 선택지 문자열을 받는다.
      if (options == null || !options.contains(value)) {
        throw new IllegalArgumentException("현재 질문의 선택지 중 하나를 선택해 주세요.");
      }

      return value;

    } catch (JsonProcessingException exception) {
      throw new IllegalStateException("저장된 선택지를 읽을 수 없습니다.", exception);
    }
  }

  private Map<String, Object> requireOwned(long experienceId, String userId) {

    if (userId == null || userId.trim().isEmpty()) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
    }

    Map<String, Object> experience = experienceMapper.findOwnedExperience(experienceId, userId);

    if (experience == null) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    return experience;
  }

  private Map<String, Object> requireQuestion(long experienceId, long questionId) {

    Map<String, Object> question = experienceMapper.findQuestionById(experienceId, questionId);

    if (question == null) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    return question;
  }

  private int number(Map<String, Object> values, String key) {
    return ((Number) values.get(key)).intValue();
  }

  private ResponseStatusException conflict(String message) {
    return new ResponseStatusException(HttpStatus.CONFLICT, message);
  }
}