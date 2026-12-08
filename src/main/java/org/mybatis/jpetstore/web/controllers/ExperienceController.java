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
package org.mybatis.jpetstore.web.controllers;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.mybatis.jpetstore.domain.Item;
import org.mybatis.jpetstore.domain.Product;
import org.mybatis.jpetstore.dto.PreviousTurn;
import org.mybatis.jpetstore.mapper.ExperienceMapper;
import org.mybatis.jpetstore.service.CatalogService;
import org.mybatis.jpetstore.service.ExperienceService;
import org.mybatis.jpetstore.support.PetNameText;
import org.mybatis.jpetstore.web.AnimalPresentation;
import org.mybatis.jpetstore.web.ReportPresentation;
import org.mybatis.jpetstore.web.controllers.AccountController.AccountSession;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

@Controller
@RequestMapping("/experience")
public class ExperienceController {

  private static final TypeReference<List<String>> OPTION_LIST = new TypeReference<List<String>>() {
  };

  private final ExperienceService experienceService;
  private final ExperienceMapper experienceMapper;
  private final CatalogService catalogService;
  private final org.mybatis.jpetstore.mapper.ReportMapper reportMapper;
  private final org.mybatis.jpetstore.service.ExperienceQuestionWorkflow questions;
  private final ObjectMapper objectMapper = new ObjectMapper();

  public ExperienceController(ExperienceService experienceService, ExperienceMapper experienceMapper,
      CatalogService catalogService, org.mybatis.jpetstore.mapper.ReportMapper reportMapper,
      org.mybatis.jpetstore.service.ExperienceQuestionWorkflow questions) {
    this.questions = questions;
    this.reportMapper = reportMapper;
    this.experienceService = experienceService;
    this.experienceMapper = experienceMapper;
    this.catalogService = catalogService;
  }

  @GetMapping("/setup")
  public String setup(@RequestParam(value = "itemId", required = false) String itemId, HttpServletRequest request,
      HttpServletResponse response, Model model) {

    AccountSession accountSession = currentAccount(request);

    if (accountSession == null) {
      return loginRequired(setupUrl(request, itemId), response, model);
    }

    Item item = requireItem(itemId);
    String username = accountSession.getAccount().getUsername();

    OptionalLong active = experienceService.findActiveExperienceId(username, item.getItemId());

    if (active.isPresent()) {
      return "redirect:/experience/" + active.getAsLong();
    }

    addSetupModel(item, request, model);
    return "experience/Setup";
  }

  @PostMapping("/start")
  public String start(@RequestParam(value = "itemId", required = false) String itemId,
      @RequestParam(value = "monthlyBudget", required = false) Integer monthlyBudget,
      @RequestParam(value = "absenceRange", required = false) String absenceRange,
      @RequestParam(value = "hasExistingPet", required = false) Boolean hasExistingPet,
      @RequestParam(value = "existingPetType", required = false) String existingPetType,
      @RequestParam(value = "petName", required = false) String petName, HttpServletRequest request,
      HttpServletResponse response, Model model) {

    AccountSession accountSession = currentAccount(request);

    if (accountSession == null) {
      // 로그인 후 다시 열 수 있도록 설정 화면 주소를 전달한다.
      return loginRequired(setupUrl(request, itemId), response, model);
    }

    Item item = requireItem(itemId);

    try {
      // 외출 시간은 숫자 문자열로 받고 서비스에서 범위를 검증한다.
      // 새 체험의 기간은 서비스에서 항상 3일로 저장한다.
      long experienceId = experienceService.start(accountSession.getAccount().getUsername(), item.getItemId(),
          monthlyBudget, absenceRange, hasExistingPet, existingPetType, petName);

      try {
        questions.generateIfPending(experienceId, accountSession.getAccount().getUsername(), true);
      } catch (IllegalStateException failure) {
        /* Redirect to persisted failure state for retry. */ }
      // 생성 결과 상태를 조회 화면에서 표시한다.
      return "redirect:/experience/" + experienceId;

    } catch (IllegalArgumentException exception) {
      response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
      addSetupModel(item, request, model);

      model.addAttribute("errorMessage", exception.getMessage());
      model.addAttribute("monthlyBudget", monthlyBudget);
      model.addAttribute("absenceRange", absenceRange);
      model.addAttribute("hasExistingPet", hasExistingPet);
      model.addAttribute("existingPetType", existingPetType);
      model.addAttribute("petName", petName);

      return "experience/Setup";
    }
  }

  @GetMapping("/{id}")
  public String viewExperience(@PathVariable("id") long experienceId, HttpServletRequest request,
      HttpServletResponse response, Model model) {

    String viewUrl = request.getContextPath() + "/experience/" + experienceId;

    AccountSession accountSession = currentAccount(request);

    if (accountSession == null) {
      return loginRequired(viewUrl, response, model);
    }

    Map<String, Object> experience = experienceService.findOwnedExperience(experienceId,
        accountSession.getAccount().getUsername());

    // 없는 체험과 다른 회원의 체험은 동일하게 404로 처리한다.
    if (experience == null) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    int day = ((Number) experience.get("currentDay")).intValue();
    int questionNumber = ((Number) experience.get("questionNumber")).intValue();
    int totalDays = ((Number) experience.get("totalDays")).intValue();
    String status = (String) experience.get("status");

    List<Map<String, Object>> answeredQuestions = experienceMapper.findAnsweredQuestions(experienceId);

    boolean reportStage = "REPORT_PENDING".equals(status) || "REPORT_FAILED".equals(status)
        || "COMPLETED".equals(status);

    boolean isDayComplete = "DAY_COMPLETE".equals(status);

    // 기본 3일의 마지막 답변을 저장한 뒤 추가 체험 여부를 선택한다.
    boolean canExtend = isDayComplete && day == 3 && totalDays == 3 && questionNumber == 4;

    boolean canNextDay = isDayComplete && day < totalDays && questionNumber == 4;

    model.addAttribute("experienceId", experienceId);
    model.addAttribute("status", status);
    model.addAttribute("petName", experience.get("petName"));
    model.addAttribute("currentDay", day);
    model.addAttribute("questionNumber", questionNumber);
    model.addAttribute("totalDays", totalDays);
    model.addAttribute("savedCount", answeredQuestions.size());

    // 기존 화면 모델과 맞추어 리포트 단계도 답변 종료 상태로 표시한다.
    model.addAttribute("dayComplete", isDayComplete || reportStage);
    model.addAttribute("reportStage", reportStage);
    model.addAttribute("canExtend", canExtend);
    model.addAttribute("canFinish", canExtend);
    model.addAttribute("canNextDay", canNextDay);

    model.addAttribute("generationState", "");
    model.addAttribute("answerUrl", viewUrl + "/answer");
    model.addAttribute("statusUrl", viewUrl);
    model.addAttribute("options", Collections.emptyList());
    model.addAttribute("dayAnswers", Collections.emptyList());

    Item item = catalogService.getItem((String) experience.get("itemId"));

    Product product = item == null ? null : item.getProduct();
    addAnimalModel(product, model);
    model.addAttribute("dayTitle", AnimalPresentation.dayTitle(product == null ? null : product.getProductId(), day));
    if ("AWAITING_ANSWER".equals(status) && product != null && "FISH".equals(product.getCategoryId())) {
      model.addAttribute("sceneAction", "SWIM");
    }

    PetNameText pet = new PetNameText((String) experience.get("petName"),
        product == null ? null : product.getCategoryId(), (Boolean) experience.get("hasExistingPet"));
    // 조회 요청에서는 저장된 상태만 읽고 생성이나 진행 변경을 하지 않는다.
    switch (status) {
      case "AWAITING_ANSWER": {
        Map<String, Object> question = requireQuestion(experienceId, day, questionNumber);

        model.addAttribute("questionId", question.get("questionId"));
        model.addAttribute("questionText", pet.question((String) question.get("questionText")));
        model.addAttribute("answerType", question.get("answerType"));
        model.addAttribute("options", readOptions((String) question.get("optionsJson")));
        break;
      }

      case "DAY_COMPLETE": {
        List<PreviousTurn> dayAnswers = new ArrayList<>();

        for (Map<String, Object> answered : answeredQuestions) {
          if (((Number) answered.get("dayNumber")).intValue() == day) {
            dayAnswers.add(ReportPresentation.savedTurn(answered, pet));
          }
        }

        model.addAttribute("dayAnswers", dayAnswers);

        // 다음 날 이동이나 추가 체험 선택에 사용할 마지막 질문 ID다.
        model.addAttribute("questionId", requireQuestion(experienceId, day, 4).get("questionId"));
        break;
      }

      case "QUESTION_PENDING":
      case "REPORT_PENDING":
        model.addAttribute("generationState", status);
        break;

      case "QUESTION_FAILED":
      case "REPORT_FAILED":
        model.addAttribute("generationState", status);
        model.addAttribute("retryUrl", viewUrl + "/retry");

        // 실제 질문 ID와 구분되는 재시도 상태 표시값이다.
        model.addAttribute("retryToken", status + "-" + day + "-" + questionNumber);
        break;

      case "COMPLETED":
        org.mybatis.jpetstore.domain.ExperienceReport report = reportMapper.findByExperienceIdAndUserId(experienceId,
            accountSession.getAccount().getUsername());
        if (report != null) {
          model.addAttribute("reportUrl", request.getContextPath() + "/reports/" + report.getReportId());
        }
        break;

      default:
        throw new IllegalStateException("알 수 없는 체험 상태입니다: " + status);
    }

    return "experience/Question";
  }

  private AccountSession currentAccount(HttpServletRequest request) {
    HttpSession session = request.getSession(false);
    Object value = session == null ? null : session.getAttribute("accountBean");

    if (!(value instanceof AccountSession)) {
      return null;
    }

    AccountSession accountSession = (AccountSession) value;
    return accountSession.isAuthenticated() ? accountSession : null;
  }

  private String loginRequired(String returnUrl, HttpServletResponse response, Model model) {

    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
    model.addAttribute("returnUrl", returnUrl);
    return "experience/Login";
  }

  private Item requireItem(String itemId) {
    if (itemId == null || itemId.trim().isEmpty()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "상품 항목 ID가 필요합니다.");
    }

    Item item = catalogService.getItem(itemId.trim());

    if (item == null) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    return item;
  }

  private void addSetupModel(Item item, HttpServletRequest request, Model model) {

    model.addAttribute("item", item);
    model.addAttribute("itemId", item.getItemId());
    model.addAttribute("totalDays", 3);
    model.addAttribute("startUrl", request.getContextPath() + "/experience/start");
    model.addAttribute("setupDescription", AnimalPresentation.setupDescription(item.getProduct()));

    addAnimalModel(item.getProduct(), model);
  }

  private void addAnimalModel(Product product, Model model) {
    if (product != null) {
      String categoryId = product.getCategoryId();
      String productId = product.getProductId();
      model.addAttribute("product", product);
      model.addAttribute("categoryId", categoryId);
      model.addAttribute("productId", productId);
      model.addAttribute("animalSprite", AnimalPresentation.sprite(productId, categoryId));
    }
  }

  private String setupUrl(HttpServletRequest request, String itemId) {
    UriComponentsBuilder builder = UriComponentsBuilder.fromPath(request.getContextPath() + "/experience/setup");

    if (itemId != null && !itemId.trim().isEmpty()) {
      builder.queryParam("itemId", itemId.trim());
    }

    return builder.build().encode().toUriString();
  }

  private Map<String, Object> requireQuestion(long experienceId, int day, int number) {

    Map<String, Object> question = experienceMapper.findQuestion(experienceId, day, number);

    if (question == null) {
      throw new IllegalStateException("현재 체험 상태에 해당하는 질문이 없습니다.");
    }

    return question;
  }

  private List<String> readOptions(String optionsJson) {
    if (optionsJson == null || optionsJson.trim().isEmpty()) {
      return Collections.emptyList();
    }

    try {
      List<String> options = objectMapper.readValue(optionsJson, OPTION_LIST);

      return options == null ? Collections.emptyList() : options;

    } catch (JsonProcessingException exception) {
      throw new IllegalStateException("저장된 선택지를 읽을 수 없습니다.", exception);
    }
  }
}
