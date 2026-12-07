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

import java.util.Collections;

import javax.sql.DataSource;

import org.junit.jupiter.api.*;
import org.mybatis.jpetstore.ai.*;
import org.mybatis.jpetstore.domain.Account;
import org.mybatis.jpetstore.domain.ExperienceReport;
import org.mybatis.jpetstore.mapper.*;
import org.mybatis.jpetstore.web.controllers.*;
import org.springframework.context.support.FileSystemXmlApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

class BackendReportIntegrationTest {
  private FileSystemXmlApplicationContext app;
  private JdbcTemplate jdbc;
  private ExperienceReportWorkflow workflow;
  private long id;
  private long last;
  private MockHttpServletRequest request;

  @BeforeEach
  void setup() {
    app = new FileSystemXmlApplicationContext("src/main/webapp/WEB-INF/applicationContext.xml");
    jdbc = new JdbcTemplate(app.getBean(DataSource.class));
    workflow = app.getBean(ExperienceReportWorkflow.class);
    id = app.getBean(ExperienceService.class).start("j2ee", "EST-1", 100000, "8", false, null, "테스트");
    request = new MockHttpServletRequest();
    Account account = new Account();
    account.setUsername("j2ee");
    request.getSession().setAttribute("accountBean",
        new AccountController.AccountSession(account, Collections.emptyList(), true));
  }

  @AfterEach
  void close() {
    if (app != null)
      app.close();
  }

  @Test
  void overlappingQuestionsCallAiOnceAndKeepOwnershipChecks() throws Exception {
    java.util.concurrent.CountDownLatch entered = new java.util.concurrent.CountDownLatch(1);
    java.util.concurrent.CountDownLatch release = new java.util.concurrent.CountDownLatch(1);
    java.util.concurrent.atomic.AtomicInteger calls = new java.util.concurrent.atomic.AtomicInteger();
    AiQuestionService ai = new AiQuestionService(input -> {
      calls.incrementAndGet();
      entered.countDown();
      try {
        if (!release.await(10, java.util.concurrent.TimeUnit.SECONDS))
          throw new IllegalStateException();
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new IllegalStateException();
      }
      return new StubAiClient().generateQuestion(input);
    });
    ExperienceQuestionWorkflow first = new ExperienceQuestionWorkflow(app.getBean(ExperienceMapper.class), ai,
        app.getBean(DataSource.class), app.getBean(PlatformTransactionManager.class));
    ExperienceQuestionWorkflow second = new ExperienceQuestionWorkflow(app.getBean(ExperienceMapper.class), ai,
        app.getBean(DataSource.class), app.getBean(PlatformTransactionManager.class));
    java.util.concurrent.ExecutorService executor = java.util.concurrent.Executors.newSingleThreadExecutor();
    try {
      java.util.concurrent.Future<Boolean> result = executor.submit(() -> first.generateIfPending(id, "j2ee", true));
      assertTrue(entered.await(5, java.util.concurrent.TimeUnit.SECONDS));
      assertThrows(ResponseStatusException.class, () -> second.generateIfPending(id, "ACID", true));
      assertTrue(second.generateIfPending(id, "j2ee", true));
      assertEquals(1, calls.get());
      release.countDown();
      assertTrue(result.get(5, java.util.concurrent.TimeUnit.SECONDS));
      assertTrue(second.generateIfPending(id, "j2ee", true));
      assertEquals(1, calls.get());
      assertEquals("AWAITING_ANSWER", status());
    } finally {
      release.countDown();
      executor.shutdownNow();
    }
  }

  @Test
  void overlappingReportsCallAiOnceThenReuseSavedReport() throws Exception {
    seed(3, true);
    jdbc.update("UPDATE experience SET status='REPORT_PENDING' WHERE experience_id=?", id);
    java.util.concurrent.CountDownLatch entered = new java.util.concurrent.CountDownLatch(1);
    java.util.concurrent.CountDownLatch release = new java.util.concurrent.CountDownLatch(1);
    java.util.concurrent.atomic.AtomicInteger calls = new java.util.concurrent.atomic.AtomicInteger();
    ReportAiClient ai = context -> {
      calls.incrementAndGet();
      entered.countDown();
      try {
        if (!release.await(10, java.util.concurrent.TimeUnit.SECONDS))
          throw new IllegalStateException();
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new IllegalStateException();
      }
      return new StubReportAiClient().generateReport(context);
    };
    ReportGenerationService generation = new ReportGenerationService(app.getBean(ReportMapper.class),
        app.getBean(DatabaseReportAdapter.class), ai, app.getBean(ReportService.class));
    ExperienceReportWorkflow first = new ExperienceReportWorkflow(app.getBean(ExperienceMapper.class),
        app.getBean(ReportMapper.class), generation, app.getBean(DataSource.class),
        app.getBean(PlatformTransactionManager.class));
    ExperienceReportWorkflow second = new ExperienceReportWorkflow(app.getBean(ExperienceMapper.class),
        app.getBean(ReportMapper.class), generation, app.getBean(DataSource.class),
        app.getBean(PlatformTransactionManager.class));
    java.util.concurrent.ExecutorService executor = java.util.concurrent.Executors.newSingleThreadExecutor();
    try {
      java.util.concurrent.Future<ExperienceReport> result = executor
          .submit(() -> first.generateIfPending(id, "j2ee", true));
      assertTrue(entered.await(5, java.util.concurrent.TimeUnit.SECONDS));
      assertThrows(ResponseStatusException.class, () -> second.generateIfPending(id, "ACID", true));
      assertNull(second.generateIfPending(id, "j2ee", true));
      assertEquals(1, calls.get());
      release.countDown();
      assertNotNull(result.get(5, java.util.concurrent.TimeUnit.SECONDS));
      assertNotNull(second.generateIfPending(id, "j2ee", true));
      assertEquals(1, calls.get());
      assertEquals("COMPLETED", status());
    } finally {
      release.countDown();
      executor.shutdownNow();
    }
  }

  private void seed(int days, boolean lastAnswered) {
    jdbc.update(
        "UPDATE experience SET total_days=?,current_day=?,question_number=4,status='AWAITING_ANSWER' WHERE experience_id=?",
        days, days, id);
    for (int i = 0; i < days * 4; i++) {
      jdbc.update(
          "INSERT INTO experience_question(experience_id,day_number,question_number,question_text,answer_type) VALUES(?,?,?,?,?)",
          id, i / 4 + 1, i % 4 + 1, "돌봄 준비?", "text");
      long q = jdbc.queryForObject(
          "SELECT question_id FROM experience_question WHERE experience_id=? AND day_number=? AND question_number=?",
          Long.class, id, i / 4 + 1, i % 4 + 1);
      if (i < days * 4 - 1 || lastAnswered)
        jdbc.update("INSERT INTO experience_answer(question_id,answer_text) VALUES(?,?)", q, "준비합니다");
      last = q;
    }
  }

  private ExperienceAnswerController controller(ExperienceReportWorkflow flow) {
    return new ExperienceAnswerController(app.getBean(ExperienceProgressService.class), flow,
        app.getBean(ExperienceQuestionWorkflow.class));
  }

  private String status() {
    return jdbc.queryForObject("SELECT status FROM experience WHERE experience_id=?", String.class, id);
  }

  @Test
  void thirdDayFinishCreatesOwnedReportAndReleasesActiveSlot() {
    seed(3, true);
    jdbc.update("UPDATE experience SET status='DAY_COMPLETE' WHERE experience_id=?", id);
    controller(workflow).submit(id, last, null, "finish", request, new MockHttpServletResponse(),
        new ExtendedModelMap(), new RedirectAttributesModelMap());
    assertEquals("COMPLETED", status());
    assertEquals(id, jdbc.queryForObject("SELECT active_slot FROM experience WHERE experience_id=?", Long.class, id));
    ExperienceReport report = workflow.generateIfPending(id, "j2ee", true);
    assertNotNull(report);
    assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM experience_report", Integer.class));
    ReportController read = new ReportController(app.getBean(ReportService.class));
    assertEquals("experience/Report", read.view(report.getReportId(), request, new ExtendedModelMap()));
    Account other = new Account();
    other.setUsername("ACID");
    request.getSession().setAttribute("accountBean",
        new AccountController.AccountSession(other, Collections.emptyList(), true));
    assertThrows(ResponseStatusException.class, () -> read.view(report.getReportId(), request, new ExtendedModelMap()));
  }

  @Test
  void seventhDayAnswerCommitsBeforeGeneration() {
    seed(7, false);
    controller(workflow).submit(id, last, "준비합니다", null, request, new MockHttpServletResponse(), new ExtendedModelMap(),
        new RedirectAttributesModelMap());
    assertEquals("COMPLETED", status());
    assertEquals(28, jdbc.queryForObject("SELECT COUNT(*) FROM experience_answer", Integer.class));
  }

  @Test
  void failureKeepsAnswersThenRetryCompletes() {
    seed(3, true);
    jdbc.update("UPDATE experience SET status='REPORT_PENDING' WHERE experience_id=?", id);
    ReportAiClient failing = context -> {
      assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
      throw new ReportGenerationException(ReportGenerationException.Code.AI_TIMEOUT, "test");
    };
    ReportGenerationService generation = new ReportGenerationService(app.getBean(ReportMapper.class),
        app.getBean(DatabaseReportAdapter.class), failing, app.getBean(ReportService.class));
    ExperienceReportWorkflow failed = new ExperienceReportWorkflow(app.getBean(ExperienceMapper.class),
        app.getBean(ReportMapper.class), generation, app.getBean(DataSource.class),
        app.getBean(PlatformTransactionManager.class));
    assertThrows(ReportGenerationException.class, () -> failed.generateIfPending(id, "j2ee", false));
    assertEquals("REPORT_FAILED", status());
    assertEquals(12, jdbc.queryForObject("SELECT COUNT(*) FROM experience_answer", Integer.class));
    controller(workflow).retry(id, request, new RedirectAttributesModelMap());
    assertEquals("COMPLETED", status());
  }

  @Test
  void rejectsMissingAnswersAndForeignOwner() {
    seed(3, false);
    jdbc.update("UPDATE experience SET status='REPORT_PENDING' WHERE experience_id=?", id);
    assertThrows(ResponseStatusException.class, () -> workflow.generateIfPending(id, "ACID", true));
    assertEquals("REPORT_PENDING", status());
    assertThrows(IllegalArgumentException.class, () -> workflow.generateIfPending(id, "j2ee", true));
    assertEquals("REPORT_FAILED", status());
    assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM experience_report", Integer.class));
  }

  @Test
  void completionFailureRollsBackReportInsert() {
    seed(3, true);
    jdbc.update("UPDATE experience SET status='REPORT_PENDING' WHERE experience_id=?", id);
    DatabaseReportAdapter broken = new DatabaseReportAdapter(app.getBean(DataSource.class),
        app.getBean(PlatformTransactionManager.class)) {
      @Override
      public void markCompleted(Long experienceId, String user) {
        super.markCompleted(experienceId, user);
        throw new IllegalStateException("test rollback after state update");
      }
    };
    ReportService save = new ReportService(app.getBean(ReportMapper.class), broken,
        app.getBean(PlatformTransactionManager.class));
    ReportGenerationService generation = new ReportGenerationService(app.getBean(ReportMapper.class), broken,
        new StubReportAiClient(), save);
    org.mybatis.jpetstore.dto.ReportGenerationRequest input = new org.mybatis.jpetstore.dto.ReportGenerationRequest();
    input.setExperienceId(id);
    input.setLoginUserId("j2ee");
    assertThrows(IllegalStateException.class, () -> generation.generateAndSaveReport(input));
    assertEquals("REPORT_PENDING", status());
    assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM experience_report", Integer.class));
    assertEquals(0L, jdbc.queryForObject("SELECT active_slot FROM experience WHERE experience_id=?", Long.class, id));
  }

  @Test
  void lateFailureDoesNotOverwriteAnotherSuccessfulGeneration() {
    seed(3, true);
    jdbc.update("UPDATE experience SET status='REPORT_PENDING' WHERE experience_id=?", id);
    ReportAiClient lateFailure = context -> {
      // Simulate another process completing persistence. Re-entering the workflow
      // in this JVM is now correctly blocked by GenerationGate.
      org.mybatis.jpetstore.dto.ReportGenerationRequest other = new org.mybatis.jpetstore.dto.ReportGenerationRequest();
      other.setExperienceId(id);
      other.setLoginUserId("j2ee");
      app.getBean(ReportGenerationService.class).generateAndSaveReport(other);
      throw new ReportGenerationException(ReportGenerationException.Code.AI_TIMEOUT, "late failure");
    };
    ReportGenerationService generation = new ReportGenerationService(app.getBean(ReportMapper.class),
        app.getBean(DatabaseReportAdapter.class), lateFailure, app.getBean(ReportService.class));
    ExperienceReportWorkflow late = new ExperienceReportWorkflow(app.getBean(ExperienceMapper.class),
        app.getBean(ReportMapper.class), generation, app.getBean(DataSource.class),
        app.getBean(PlatformTransactionManager.class));
    assertThrows(ReportGenerationException.class, () -> late.generateIfPending(id, "j2ee", true));
    assertEquals("COMPLETED", status());
    assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM experience_report", Integer.class));
  }

  @Test
  void extensionDoesNotGenerateThreeDayReport() {
    seed(3, true);
    jdbc.update("UPDATE experience SET status='DAY_COMPLETE' WHERE experience_id=?", id);
    controller(workflow).submit(id, last, null, "extend", request, new MockHttpServletResponse(),
        new ExtendedModelMap(), new RedirectAttributesModelMap());
    assertEquals("AWAITING_ANSWER", status());
    assertEquals(7, jdbc.queryForObject("SELECT total_days FROM experience WHERE experience_id=?", Integer.class, id));
    assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM experience_report", Integer.class));
    assertThrows(ResponseStatusException.class, () -> workflow.generateIfPending(id, "j2ee", true));
    assertTrue(app.getBean("reportAiClient") instanceof StubReportAiClient);
  }

  @Test
  void completeThreeDayJourneyWithoutSeededQuestions() throws Exception {
    journey(3);
  }

  @Test
  void completeSevenDayJourneyWithoutSeededQuestions() throws Exception {
    journey(7);
  }

  private void journey(int days) throws Exception {
    ExperienceQuestionWorkflow questions = app.getBean(ExperienceQuestionWorkflow.class);
    questions.generateIfPending(id, "j2ee", false);
    ExperienceAnswerController controller = controller(workflow);
    ExperienceMapper mapper = app.getBean(ExperienceMapper.class);
    for (int day = 1; day <= days; day++) {
      long finalId = 0;
      for (int number = 1; number <= 4; number++) {
        assertEquals("AWAITING_ANSWER", status());
        java.util.Map<String, Object> q = mapper.findQuestion(id, day, number);
        assertNotNull(q);
        finalId = ((Number) q.get("questionId")).longValue();
        String answer = "준비할 사항을 확인합니다";
        if ("choice".equals(q.get("answerType"))) {
          answer = new com.fasterxml.jackson.databind.ObjectMapper().readTree((String) q.get("optionsJson")).get(0)
              .asText();
        }
        controller.submit(id, finalId, answer, null, request, new MockHttpServletResponse(), new ExtendedModelMap(),
            new RedirectAttributesModelMap());
        // A repeated identical answer must not advance again or duplicate questions.
        controller.submit(id, finalId, answer, null, request, new MockHttpServletResponse(), new ExtendedModelMap(),
            new RedirectAttributesModelMap());
      }
      if (day < 7) {
        String action = day == 3 ? (days == 7 ? "extend" : "finish") : "nextDay";
        controller.submit(id, finalId, null, action, request, new MockHttpServletResponse(), new ExtendedModelMap(),
            new RedirectAttributesModelMap());
      }
    }
    assertEquals("COMPLETED", status());
    assertEquals(days * 4, jdbc.queryForObject("SELECT COUNT(*) FROM experience_question", Integer.class));
    assertEquals(days * 4, jdbc.queryForObject("SELECT COUNT(*) FROM experience_answer", Integer.class));
    assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM experience_report", Integer.class));
  }

  @Test
  void failedQuestionCanBeRetriedWithoutLosingProgress() {
    AiClient failing = input -> {
      throw new IllegalStateException("test");
    };
    ExperienceQuestionWorkflow broken = new ExperienceQuestionWorkflow(app.getBean(ExperienceMapper.class),
        new AiQuestionService(failing), app.getBean(DataSource.class), app.getBean(PlatformTransactionManager.class));
    assertThrows(IllegalStateException.class, () -> broken.generateIfPending(id, "j2ee", false));
    assertEquals("QUESTION_FAILED", status());
    controller(workflow).retry(id, request, new RedirectAttributesModelMap());
    assertEquals("AWAITING_ANSWER", status());
    assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM experience_question", Integer.class));
    assertThrows(ResponseStatusException.class, () -> broken.generateIfPending(id, "ACID", true));
    assertEquals("AWAITING_ANSWER", status());
  }

  @Test
  void mvcSetupStartAndQuestionRoutesUseSessionAndStoredState() throws Exception {
    org.springframework.web.context.support.XmlWebApplicationContext web = new org.springframework.web.context.support.XmlWebApplicationContext();
    web.setParent(app);
    web.setServletContext(new org.springframework.mock.web.MockServletContext("src/main/webapp"));
    web.setConfigLocation("file:src/main/webapp/WEB-INF/spring-mvc.xml");
    web.refresh();
    try {
      org.springframework.test.web.servlet.MockMvc mvc = org.springframework.test.web.servlet.setup.MockMvcBuilders
          .webAppContextSetup(web).build();
      org.springframework.mock.web.MockHttpSession session = (org.springframework.mock.web.MockHttpSession) request
          .getSession();
      mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/experience/setup")
          .param("itemId", "EST-2").session(session))
          .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
          .andExpect(result -> assertEquals("experience/Setup", result.getModelAndView().getViewName()));
      mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/experience/start")
          .param("itemId", "EST-2").param("monthlyBudget", "1000").param("absenceRange", "30")
          .param("hasExistingPet", "false").param("petName", "테스트").session(session))
          .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isBadRequest())
          .andExpect(result -> assertEquals("experience/Setup", result.getModelAndView().getViewName()));
      mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/experience/start")
          .param("itemId", "EST-1").param("monthlyBudget", "1000").param("absenceRange", "8")
          .param("hasExistingPet", "false").param("petName", "테스트").session(session))
          .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().is3xxRedirection());
      assertEquals("AWAITING_ANSWER", status());
      mvc.perform(
          org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/experience/" + id).session(session))
          .andExpect(result -> assertEquals("experience/Question", result.getModelAndView().getViewName()))
          .andExpect(result -> assertNotNull(result.getModelAndView().getModel().get("questionId")));
      mvc.perform(
          org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/experience/" + id + "/retry"))
          .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isUnauthorized());
    } finally {
      web.close();
    }
  }
}
