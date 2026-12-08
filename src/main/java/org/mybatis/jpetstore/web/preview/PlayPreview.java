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

import java.io.IOException;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.mybatis.jpetstore.ai.StubAiClient;
import org.mybatis.jpetstore.dto.GeneratedQuestion;
import org.mybatis.jpetstore.dto.PreviousTurn;
import org.mybatis.jpetstore.dto.QuestionGenerationRequest;
import org.mybatis.jpetstore.service.AiQuestionService;
import org.mybatis.jpetstore.service.CareMaterialCatalog;
import org.mybatis.jpetstore.web.AnimalPresentation;

/** Session-scoped sample experience for front-end development. */
public class PlayPreview implements Serializable {
  private static final long serialVersionUID = 2L;
  private static final int QUESTIONS_PER_DAY = 4;
  private static final AiQuestionService QUESTIONS = new AiQuestionService(new StubAiClient());
  private static final CareMaterialCatalog MATERIALS = new CareMaterialCatalog();
  private final List<PreviousTurn> turns = new ArrayList<>();
  private GeneratedQuestion currentQuestion;
  private String runId = UUID.randomUUID().toString();
  private int day = 1;
  private int totalDays = 3;
  private final Map<String, String> setup = new HashMap<>();
  private boolean firstQuestionText;

  private enum Generation {
    QUESTION, REPORT
  }

  private Generation generation;
  private boolean failGeneration;
  private long readyAt;
  private long completedAt;
  private int attempt;

  PlayPreview() {
  }

  PlayPreview(int totalDays, Map<String, String> setup) {
    this.totalDays = totalDays;
    if (setup != null)
      this.setup.putAll(setup);
  }

  synchronized String position(long now) {
    finishGenerationIfReady(now);
    if (turns.size() == totalDays * QUESTIONS_PER_DAY) {
      if (generation == null)
        return null;
      return failGeneration && now >= readyAt ? "리포트 생성 재시도" : "리포트 생성 중";
    }
    int within = turns.size() - (day - 1) * QUESTIONS_PER_DAY;
    return within == QUESTIONS_PER_DAY ? day + "일차 완료 · 다음 날로" : day + "일차 · " + (within + 1) + "/4";
  }

  public void handle(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
    handleAt(request, response, System.currentTimeMillis());
  }

  void handleAt(HttpServletRequest request, HttpServletResponse response, long now)
      throws IOException, ServletException {
    request.setCharacterEncoding("UTF-8");
    response.setHeader("Cache-Control", "no-store");
    PreviewAnimal animal = (PreviewAnimal) request.getAttribute("animal");
    if (animal == null)
      animal = PreviewAnimal.find("EST-16");
    String path = response.encodeURL(request.getContextPath() + "/experience/preview.jsp") + "?itemId="
        + animal.getItemId();
    synchronized (this) {
      finishGenerationIfReady(now);
      int dayStart = (day - 1) * QUESTIONS_PER_DAY;
      int answered = turns.size() - dayStart;
      boolean dayComplete = answered == QUESTIONS_PER_DAY;
      if (turns.isEmpty() && "GET".equals(request.getMethod())) {
        String type = request.getParameter("type");
        if ("text".equals(type) || "choice".equals(type)) {
          firstQuestionText = "text".equals(type);
        }
      }
      boolean firstText = turns.isEmpty() && firstQuestionText;
      // The day changes before another answer is saved. Include both in the token for stale forms.
      String questionId = runId + "-" + day + "-" + answered + (firstText ? "-text" : "") + "-" + attempt
          + (generation == null ? "" : "-gen");
      String petName = setup.get("petName");
      if (petName == null || petName.trim().isEmpty())
        petName = animal.getPetName();
      // Keep the exact prompt and choices shown to the member across reloads and the matching POST.
      if (!dayComplete && currentQuestion == null)
        currentQuestion = previewQuestion(animal, petName, answered);
      List<String> options = currentQuestion == null || firstText ? Collections.emptyList()
          : currentQuestion.getOptions();
      if ("POST".equals(request.getMethod())) {
        String error = null;
        if (questionId.equals(request.getParameter("questionId"))) {
          error = submit(request, dayComplete, options, animal, now);
        }
        if (error == null) {
          response.setStatus(HttpServletResponse.SC_SEE_OTHER);
          response.setHeader("Location", path);
          return;
        }
        response.setStatus(422);
        if ("text/plain".equals(request.getHeader("Accept"))) {
          response.setContentType("text/plain;charset=UTF-8");
          response.getWriter().write(error);
          return;
        }
        request.setAttribute("saveError", error);
        request.setAttribute("submittedAnswer", request.getParameter("answer"));
      }
      request.setAttribute("preview", true);
      request.setAttribute("petName", petName);
      request.setAttribute("animalSprite", animal.getSprite());
      request.setAttribute("itemId", animal.getItemId());
      request.setAttribute("categoryId", animal.getCategoryId());
      request.setAttribute("productId", animal.getProductId());
      request.setAttribute("seasonalCareAvailable", animal.isSeasonalCareAvailable());
      request.setAttribute("sceneAction", dayComplete ? "IDLE" : animal.action(day, answered));
      request.setAttribute("playUrl", path);
      request.setAttribute("currentDay", day);
      request.setAttribute("totalDays", totalDays);
      request.setAttribute("dayTitle", AnimalPresentation.dayTitle(animal.getProductId(), day));
      request.setAttribute("questionNumber", Math.min(answered + 1, QUESTIONS_PER_DAY));
      request.setAttribute("questionId", questionId);
      request.setAttribute("spriteUrl", request.getContextPath() + "/images/experience/" + animal.getSprite() + ".png");
      request.setAttribute("answerUrl", path + (firstText ? "&type=text" : ""));
      request.setAttribute("dayComplete", dayComplete);
      request.setAttribute("reportStage", dayComplete && day == totalDays);
      request.setAttribute("reportUrl",
          request.getContextPath() + "/experience/report.jsp?itemId=" + animal.getItemId());
      request.setAttribute("extendUrl", totalDays == 3 && animal.isSeasonalCareAvailable()
          ? request.getContextPath() + "/experience/setup.jsp?itemId=" + animal.getItemId() + "&totalDays=7" : null);
      request.setAttribute("savedCount", turns.size());
      if (generation != null) {
        boolean failed = failGeneration && now >= readyAt;
        request.setAttribute("generationState", generation.name() + (failed ? "_FAILED" : "_PENDING"));
        request.setAttribute("retryUrl", path);
        request.setAttribute("statusUrl", path);
      }
      if (dayComplete) {
        request.setAttribute("dayAnswers", new ArrayList<>(turns.subList(dayStart, turns.size())));
      } else if (currentQuestion != null) {
        request.setAttribute("options", options);
        request.setAttribute("answerType", options.isEmpty() ? "text" : "choice");
        request.setAttribute("questionText", currentQuestion.getQuestionText());
      }
    }
    request.getRequestDispatcher("/WEB-INF/jsp/experience/Question.jsp").forward(request, response);
  }

  // Use the same offline scenes for every animal. A stable run ID keeps reloads and retries on the same scene.
  private GeneratedQuestion previewQuestion(PreviewAnimal animal, String petName, int answered) {
    QuestionGenerationRequest input = new QuestionGenerationRequest();
    input.setExperienceId(Integer.toUnsignedLong(runId.hashCode()));
    input.setItemId(animal.getItemId());
    input.setProductId(animal.getProductId());
    input.setCategoryId(animal.getCategoryId());
    input.setAnimalName(animal.getLabel());
    input.setPetName(petName);
    input.setTotalDays(totalDays);
    input.setDayNumber(day);
    input.setQuestionNumber(answered + 1);
    input.setAbsenceRange(setup.get("absenceRange"));
    input.setHasExistingPet(Boolean.valueOf(setup.get("hasExistingPet")));
    input.setExistingPetType(setup.get("existingPetType"));
    if (setup.containsKey("monthlyBudget")) {
      input.setMonthlyBudget(Integer.valueOf(setup.get("monthlyBudget")));
    }
    input.setCareMaterials(MATERIALS.forDay(animal.getProductId(), animal.getCategoryId(), day));
    input.setPreviousTurns(turns);
    return QUESTIONS.generateQuestion(input);
  }

  synchronized List<PreviousTurn> reportTurns() {
    return new ArrayList<>(turns);
  }

  synchronized int totalDays() {
    return totalDays;
  }

  synchronized long completedAt() {
    return completedAt;
  }

  private String submit(HttpServletRequest request, boolean dayComplete, List<String> options, PreviewAnimal animal,
      long now) {
    String action = request.getParameter("action");
    if (generation != null) {
      if ("retry".equals(action) && failGeneration && now >= readyAt)
        schedule(generation, false, now);
      return null;
    }
    boolean simulateFailure = "1".equals(request.getParameter("failNext"));
    if ("nextDay".equals(action) && dayComplete && day < totalDays) {
      day++;
      schedule(Generation.QUESTION, simulateFailure, now);
    } else if ("extend".equals(action) && dayComplete && day == 3 && totalDays == 3
        && animal.isSeasonalCareAvailable()) {
      totalDays = 7;
      completedAt = 0L;
      day++;
      schedule(Generation.QUESTION, simulateFailure, now);
    } else if ("restart".equals(action) && dayComplete) {
      turns.clear();
      currentQuestion = null;
      completedAt = 0L;
      firstQuestionText = false;
      day = 1;
      runId = UUID.randomUUID().toString();
    } else if ("changeDuration".equals(action) && turns.isEmpty() && animal.isSeasonalCareAvailable()) {
      totalDays = totalDays == 3 ? 7 : 3;
      currentQuestion = null;
      runId = UUID.randomUUID().toString();
    } else if (action == null && !dayComplete) {
      String answer = request.getParameter("answer");
      answer = answer == null ? "" : answer.trim();
      if (answer.isEmpty() || answer.length() > 600 || (!options.isEmpty() && !options.contains(answer))) {
        return options.isEmpty() ? "답변을 1~600자로 적어 주세요." : "화면에 있는 답변 중 하나를 골라 주세요.";
      }
      PreviousTurn turn = new PreviousTurn();
      turn.setQuestionId((long) turns.size() + 1);
      turn.setDayNumber(day);
      turn.setQuestionNumber(turns.size() % QUESTIONS_PER_DAY + 1);
      turn.setQuestionText(currentQuestion.getQuestionText());
      turn.setAnswerType(options.isEmpty() ? "text" : "choice");
      turn.setAnswerText(answer);
      turns.add(turn);
      currentQuestion = null;
      if (turns.size() == totalDays * QUESTIONS_PER_DAY) {
        schedule(Generation.REPORT, simulateFailure, now);
      } else if (turns.size() % QUESTIONS_PER_DAY != 0) {
        schedule(Generation.QUESTION, simulateFailure, now);
      }
    }
    return null;
  }

  private void finishGenerationIfReady(long now) {
    if (generation != null && now >= readyAt && !failGeneration) {
      if (generation == Generation.REPORT)
        completedAt = now;
      generation = null;
    }
  }

  private void schedule(Generation stage, boolean fail, long now) {
    generation = stage;
    failGeneration = fail;
    readyAt = now + 1300;
    attempt++;
  }
}
