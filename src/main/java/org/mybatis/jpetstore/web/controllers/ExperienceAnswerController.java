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

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.mybatis.jpetstore.service.ExperienceProgressService;
import org.mybatis.jpetstore.web.controllers.AccountController.AccountSession;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/experience")
public class ExperienceAnswerController {

  private final ExperienceProgressService progressService;
  private final org.mybatis.jpetstore.service.ExperienceQuestionWorkflow questions;
  private final org.mybatis.jpetstore.service.ExperienceReportWorkflow reports;

  public ExperienceAnswerController(ExperienceProgressService progressService,
      org.mybatis.jpetstore.service.ExperienceReportWorkflow reports,
      org.mybatis.jpetstore.service.ExperienceQuestionWorkflow questions) {
    this.questions = questions;
    this.reports = reports;
    this.progressService = progressService;
  }

  @PostMapping("/{id}/answer")
  public String submit(@PathVariable("id") long experienceId,
      @RequestParam(value = "questionId", required = false) Long questionId,
      @RequestParam(value = "answer", required = false) String answer,
      @RequestParam(value = "action", required = false) String action, HttpServletRequest request,
      HttpServletResponse response, Model model, RedirectAttributes redirectAttributes) {

    String viewPath = "/experience/" + experienceId;
    AccountSession accountSession = currentAccount(request);

    if (accountSession == null) {
      response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
      model.addAttribute("returnUrl", request.getContextPath() + viewPath);
      return "experience/Login";
    }

    if (questionId == null) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "질문 ID가 필요합니다.");
    }

    String username = accountSession.getAccount().getUsername();

    try {
      if (action == null || action.trim().isEmpty()) {
        progressService.saveAnswer(experienceId, username, questionId, answer);
      } else {
        progressService.move(experienceId, username, questionId, action.trim());
      }

      // 서비스 트랜잭션은 여기까지 정상 반환되면 커밋된 상태다.
      try {
        if (!questions.generateIfPending(experienceId, username, false))
          reports.generateIfPending(experienceId, username, false);
      } catch (RuntimeException generationFailure) {
        redirectAttributes.addFlashAttribute("saveError", "답변은 저장됐지만 다음 내용을 생성하지 못했습니다. 재시도해 주세요.");
      }

    } catch (IllegalArgumentException exception) {
      // 입력 오류는 조회 화면으로 돌아가 안내하고 입력값을 복원한다.
      // 이 경우에도 302이므로 최종 저장 성공 여부와 구분해야 한다.
      redirectAttributes.addFlashAttribute("saveError", exception.getMessage());
      redirectAttributes.addFlashAttribute("submittedAnswer", answer);
    }

    return "redirect:" + viewPath;
  }

  @PostMapping("/{id}/retry")
  public String retry(@PathVariable("id") long id, HttpServletRequest request, RedirectAttributes redirectAttributes) {
    AccountSession session = currentAccount(request);
    if (session == null) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
    }
    try {
      if (!questions.generateIfPending(id, session.getAccount().getUsername(), true))
        reports.generateIfPending(id, session.getAccount().getUsername(), true);
    } catch (ResponseStatusException accessOrState) {
      throw accessOrState;
    } catch (RuntimeException generationFailure) {
      redirectAttributes.addFlashAttribute("saveError", "생성에 실패했습니다. 다시 시도해 주세요.");
    }
    return "redirect:/experience/" + id;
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
