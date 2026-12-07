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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.mybatis.jpetstore.domain.ExperienceReport;
import org.mybatis.jpetstore.domain.Item;
import org.mybatis.jpetstore.dto.GeneratedReport;
import org.mybatis.jpetstore.dto.ReportFinding;
import org.mybatis.jpetstore.mapper.ExperienceMapper;
import org.mybatis.jpetstore.service.CatalogService;
import org.mybatis.jpetstore.service.ExperienceService;
import org.mybatis.jpetstore.service.ReportService;
import org.mybatis.jpetstore.support.PetNameText;
import org.mybatis.jpetstore.web.controllers.AccountController.AccountSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class ReportController {

  private final ReportService reports;

  @Autowired
  private ExperienceService experiences;

  @Autowired
  private ExperienceMapper experienceMapper;

  @Autowired
  private CatalogService catalogService;

  public ReportController(ReportService reports) {
    this.reports = reports;
  }

  /**
   * 리포트 상세 요청에 필요한 화면 모델을 준비 저장된 데이터만 조회하며 AI를 호출하지 않음
   */
  @ModelAttribute
  public void prepareReportModel(@PathVariable(value = "id", required = false) Long reportId,
      HttpServletRequest request, HttpServletResponse response, Model model) {

    // 보관함 목록 요청에는 경로 변수 id가 없다.
    if (reportId == null) {
      return;
    }

    AccountSession accountSession = currentAccount(request);

    if (accountSession == null) {
      response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
      model.addAttribute("returnUrl", request.getContextPath() + "/reports/" + reportId);
      return;
    }

    if (reportId <= 0) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    String username = accountSession.getAccount().getUsername();

    ExperienceReport savedReport = reports.getReport(reportId, username);

    if (savedReport == null) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    Map<String, Object> experience = requireOwnedExperience(savedReport.getExperienceId(), username);

    GeneratedReport content = reports.getReportContent(reportId, username);

    if (content == null) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    List<Map<String, Object>> answeredQuestions = experienceMapper.findAnsweredQuestions(savedReport.getExperienceId());

    Map<Long, String> evidenceByQuestion = new LinkedHashMap<>();
    List<String> answerTexts = new ArrayList<>();

    for (Map<String, Object> answered : answeredQuestions) {
      long questionId = ((Number) answered.get("questionId")).longValue();

      int day = ((Number) answered.get("dayNumber")).intValue();
      int number = ((Number) answered.get("questionNumber")).intValue();

      String answerText = (String) answered.get("answerText");

      String displayText = day + "일차 " + number + "번: " + answerText;

      evidenceByQuestion.put(questionId, displayText);
      answerTexts.add(displayText);
    }

    Map<String, Object> setup = new LinkedHashMap<>();
    setup.put("monthlyBudget", experience.get("monthlyBudget"));
    setup.put("absenceRange", experience.get("absenceRange"));
    setup.put("hasExistingPet", experience.get("hasExistingPet"));
    setup.put("existingPetType", experience.get("existingPetType"));

    model.addAttribute("report", content);
    model.addAttribute("reportId", savedReport.getReportId());
    model.addAttribute("experienceId", savedReport.getExperienceId());
    model.addAttribute("petName", experience.get("petName"));
    model.addAttribute("withPetName", PetNameText.withPet((String) experience.get("petName")));
    model.addAttribute("duration", experience.get("totalDays"));
    model.addAttribute("answerCount", answeredQuestions.size());

    model.addAttribute("animal", animalModel((String) experience.get("itemId")));

    model.addAttribute("setup", setup);
    model.addAttribute("answers", answerTexts);

    model.addAttribute("preparedPoints", findingModels(content.getPreparedPoints(), evidenceByQuestion));

    model.addAttribute("followUps", findingModels(content.getImprovementPoints(), evidenceByQuestion));
  }

  @GetMapping("/reports")
  public String list(HttpServletRequest request, HttpServletResponse response, Model model) {

    AccountSession accountSession = currentAccount(request);

    if (accountSession == null) {
      response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
      model.addAttribute("returnUrl", request.getContextPath() + "/reports");
      return "experience/Login";
    }

    String username = accountSession.getAccount().getUsername();
    String contextPath = request.getContextPath();

    List<Map<String, Object>> activeExperiences = new ArrayList<>();

    for (Map<String, Object> experience : experiences.listActiveExperiences(username)) {

      Map<String, Object> row = experienceRow(experience);

      row.put("currentDay", experience.get("currentDay"));
      row.put("questionNumber", experience.get("questionNumber"));
      row.put("status", experience.get("status"));

      row.put("resumeUrl", contextPath + "/experience/" + experience.get("experienceId"));

      activeExperiences.add(row);
    }

    List<Map<String, Object>> completedReports = new ArrayList<>();

    for (ExperienceReport report : reports.listReports(username)) {
      Map<String, Object> experience = requireOwnedExperience(report.getExperienceId(), username);

      Map<String, Object> row = experienceRow(experience);

      row.put("reportId", report.getReportId());
      row.put("reportUrl", contextPath + "/reports/" + report.getReportId());

      completedReports.add(row);
    }

    model.addAttribute("activeExperiences", activeExperiences);
    model.addAttribute("completedReports", completedReports);

    return "experience/Entry";
  }

  @GetMapping("/reports/{id}")
  public String view(@PathVariable("id") Long reportId, HttpServletRequest request, Model model) {

    AccountSession accountSession = currentAccount(request);

    if (accountSession == null) {
      // MVC 요청의 401 상태와 returnUrl은 prepareReportModel에서 설정한다.
      return "experience/Login";
    }

    if (reportId == null || reportId <= 0) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    GeneratedReport content = reports.getReportContent(reportId, accountSession.getAccount().getUsername());

    if (content == null) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    model.addAttribute("report", content);
    return "experience/Report";
  }

  private Map<String, Object> requireOwnedExperience(long experienceId, String username) {

    Map<String, Object> experience = experiences.findOwnedExperience(experienceId, username);

    if (experience == null) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    return experience;
  }

  private Map<String, Object> experienceRow(Map<String, Object> experience) {

    Map<String, Object> row = new LinkedHashMap<>();
    Map<String, Object> animal = animalModel((String) experience.get("itemId"));

    row.put("experienceId", experience.get("experienceId"));
    row.put("itemId", experience.get("itemId"));
    row.put("petName", experience.get("petName"));
    row.put("totalDays", experience.get("totalDays"));
    row.put("animalLabel", animal.get("label"));

    return row;
  }

  private Map<String, Object> animalModel(String itemId) {
    Item item = catalogService.getItem(itemId);

    String label = itemId;
    String sprite = "paw";

    if (item != null && item.getProduct() != null) {
      label = item.getProduct().getName();

      String categoryId = item.getProduct().getCategoryId();
      String productId = item.getProduct().getProductId();

      if ("CATS".equals(categoryId)) {
        sprite = "ginger-cat";
      } else if ("DOGS".equals(categoryId)) {
        sprite = "retriever";
      } else if ("FISH".equals(categoryId)) {
        sprite = "goldfish";
      } else if ("BIRDS".equals(categoryId)) {
        sprite = "parrot";
      } else if ("REPTILES".equals(categoryId)) {
        sprite = "RP-SN-01".equals(productId) ? "snake" : "iguana";
      }
    }

    Map<String, Object> animal = new LinkedHashMap<>();
    animal.put("itemId", itemId);
    animal.put("label", label);
    animal.put("sprite", sprite);

    return animal;
  }

  private List<Map<String, String>> findingModels(List<ReportFinding> findings, Map<Long, String> evidenceByQuestion) {

    List<Map<String, String>> result = new ArrayList<>();

    if (findings == null) {
      return result;
    }

    for (ReportFinding finding : findings) {
      StringJoiner evidence = new StringJoiner(" / ");

      for (Long questionId : finding.getEvidenceQuestionIds()) {
        String answer = evidenceByQuestion.get(questionId);

        if (answer == null) {
          throw new IllegalStateException("리포트 근거에 해당하는 저장 답변을 찾을 수 없습니다.");
        }

        evidence.add(answer);
      }

      Map<String, String> row = new LinkedHashMap<>();
      row.put("title", finding.getDescription());
      row.put("description", finding.getDescription());
      row.put("question", finding.getCheckQuestion());
      row.put("evidence", evidence.toString());

      result.add(row);
    }

    return result;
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
}