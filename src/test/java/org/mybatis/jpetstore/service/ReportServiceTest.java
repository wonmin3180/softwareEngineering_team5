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
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.LongStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mybatis.jpetstore.domain.ExperienceReport;
import org.mybatis.jpetstore.dto.GeneratedReport;
import org.mybatis.jpetstore.dto.ReportFinding;
import org.mybatis.jpetstore.dto.ReportGenerationContext;
import org.mybatis.jpetstore.dto.ReportGenerationRequest;
import org.mybatis.jpetstore.mapper.ReportMapper;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabase;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;

class ReportServiceTest {

  private EmbeddedDatabase database;
  private JdbcTemplate jdbc;
  private ReportService service;
  private ReportMapper reportMapper;
  private boolean failCompletion;
  private boolean ready;

  @BeforeEach
  void setUp() throws Exception {
    ready = true;
    database = new EmbeddedDatabaseBuilder().generateUniqueName(true).setType(EmbeddedDatabaseType.HSQL)
        .setScriptEncoding("UTF-8").addScript("database/report-test-experience.sql")
        .addScript("database/experience-report-schema.sql").build();
    jdbc = new JdbcTemplate(database);
    jdbc.execute("ALTER TABLE experience ADD COLUMN status VARCHAR(30) DEFAULT 'REPORT_PENDING' NOT NULL");

    SqlSessionFactoryBean factory = new SqlSessionFactoryBean();
    factory.setDataSource(database);
    factory.setMapperLocations(new ClassPathResource("org/mybatis/jpetstore/mapper/ReportMapper.xml"));
    ReportMapper mapper = new SqlSessionTemplate(factory.getObject()).getMapper(ReportMapper.class);
    reportMapper = mapper;

    // Test adapter only. Backend 1 must validate real positions and answers.
    ReportExperienceGateway gateway = new ReportExperienceGateway() {
      public void lockOwnedExperience(Long id, String user) {
        if (jdbc.queryForList(
            "SELECT experience_id FROM experience " + "WHERE experience_id = ? AND user_id = ? FOR UPDATE", id, user)
            .isEmpty()) {
          throw new IllegalArgumentException("체험을 찾을 수 없습니다.");
        }
      }

      public Set<Long> requireCompleteAnswerIds(Long id, String user) {
        if (!ready) {
          throw new IllegalStateException("답변이 완료되지 않았습니다.");
        }
        return LongStream.rangeClosed(101, 112).boxed().collect(Collectors.toSet());
      }

      public void markCompleted(Long id, String user) {
        jdbc.update("UPDATE experience SET status = 'COMPLETED' WHERE experience_id = ? AND user_id = ?", id, user);
        if (failCompletion) {
          throw new IllegalStateException("완료 처리 실패");
        }
      }
    };
    service = new ReportService(mapper, gateway, new DataSourceTransactionManager(database));
  }

  @AfterEach
  void tearDown() {
    if (database != null) {
      database.shutdown();
    }
  }

  @Test
  void savesContentAndCompletesExperience() {
    ExperienceReport saved = service.saveGeneratedReport(request("owner"), generated(101L));
    assertNotNull(saved.getReportId());
    assertNotNull(saved.getCreatedAt());
    assertEquals("COMPLETED", status());
    GeneratedReport content = service.getReportContent(saved.getReportId(), "owner");
    assertEquals("공간 준비 계획", content.getPreparedPoints().get(0).getDescription());
    assertEquals(Collections.singletonList(101L), content.getPreparedPoints().get(0).getEvidenceQuestionIds());
  }

  @Test
  void retryReturnsExistingReportEvenWithoutNewContent() {
    ExperienceReport first = service.saveGeneratedReport(request("owner"), generated(101L));
    ready = false;
    ExperienceReport retry = service.saveGeneratedReport(request("owner"), null);
    assertEquals(first.getReportId(), retry.getReportId());
    assertEquals(1, count());
  }

  @Test
  void completionFailureRollsBackInsertAndStatus() {
    failCompletion = true;
    assertThrows(IllegalStateException.class, () -> service.saveGeneratedReport(request("owner"), generated(101L)));
    assertEquals(0, count());
    assertEquals("REPORT_PENDING", status());
  }

  @Test
  void rejectsForeignEvidenceBeforeSaving() {
    assertThrows(IllegalStateException.class, () -> service.saveGeneratedReport(request("owner"), generated(999L)));
    assertEquals(0, count());
    assertEquals("REPORT_PENDING", status());
  }

  @Test
  void rejectsIncompleteExperience() {
    ready = false;
    assertThrows(IllegalStateException.class, () -> service.saveGeneratedReport(request("owner"), generated(101L)));
    assertEquals(0, count());
  }

  @Test
  void rejectsAnotherOwnerAndHidesTheirReport() {
    assertThrows(IllegalArgumentException.class, () -> service.saveGeneratedReport(request("other"), generated(101L)));
    ExperienceReport saved = service.saveGeneratedReport(request("owner"), generated(101L));
    assertNull(service.getReport(saved.getReportId(), "other"));
    assertNull(service.getReportContent(saved.getReportId(), "other"));
    assertTrue(service.listReports("other").isEmpty());
    assertEquals(1, service.listReports("owner").size());
  }

  @Test
  void rejectsMissingLogin() {
    assertThrows(IllegalArgumentException.class, () -> service.saveGeneratedReport(request(" "), generated(101L)));
    assertThrows(IllegalArgumentException.class, () -> service.listReports(null));
    assertEquals(0, count());
  }

  @Test
  void generationPipelinePersistsStubAndRetrySkipsAi() {
    java.util.concurrent.atomic.AtomicInteger calls = new java.util.concurrent.atomic.AtomicInteger();
    org.mybatis.jpetstore.ai.ReportAiClient ai = context -> {
      calls.incrementAndGet();
      assertFalse(
          org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive());
      return new org.mybatis.jpetstore.ai.StubReportAiClient().generateReport(context);
    };
    ReportGenerationContext answers = ReportTestFixtures.context(3);
    answers.getTurns().get(0).setAnswerType("choice");
    answers.getTurns().get(0).setAnswerText("조용한 방에 숨을 곳을 둘게");
    answers.getTurns().get(4).setAnswerType("choice");
    answers.getTurns().get(4).setAnswerText("가족에게 저녁 돌봄을 부탁할게");
    answers.getTurns().get(8).setAnswerType("choice");
    answers.getTurns().get(8).setAnswerText("어제와 움직임을 비교할게");
    ReportGenerationService generation = new ReportGenerationService(reportMapper, (id, user) -> answers, ai, service);
    ExperienceReport first = generation.generateAndSaveReport(request("owner"));
    ExperienceReport retry = generation.generateAndSaveReport(request("owner"));
    assertEquals(first.getReportId(), retry.getReportId());
    assertEquals(1, calls.get());
    assertEquals(1, count());
    assertEquals("COMPLETED", status());
    GeneratedReport saved = service.getReportContent(first.getReportId(), "owner");
    assertEquals(3, saved.getPreparedPoints().size());
    for (int day = 0; day < 3; day++) {
      ReportFinding point = saved.getPreparedPoints().get(day);
      assertFalse(point.getDescription().trim().isEmpty());
      assertEquals(Collections.singletonList(101L + 4 * day), point.getEvidenceQuestionIds());
    }
    assertEquals(Collections.singletonList(112L), saved.getImprovementPoints().get(0).getEvidenceQuestionIds());
  }

  @Test
  void generationTimeoutLeavesDatabaseUntouchedAndCanRetry() {
    ReportGenerationService failing = new ReportGenerationService(reportMapper,
        (id, user) -> ReportTestFixtures.context(3),
        new org.mybatis.jpetstore.ai.StubReportAiClient(org.mybatis.jpetstore.ai.StubReportAiClient.Mode.TIMEOUT),
        service);
    assertThrows(org.mybatis.jpetstore.ai.ReportGenerationException.class,
        () -> failing.generateAndSaveReport(request("owner")));
    assertEquals(0, count());
    assertEquals("REPORT_PENDING", status());

    ReportGenerationService retry = new ReportGenerationService(reportMapper,
        (id, user) -> ReportTestFixtures.context(3), new org.mybatis.jpetstore.ai.StubReportAiClient(), service);
    assertNotNull(retry.generateAndSaveReport(request("owner")).getReportId());
    assertEquals(1, count());
    assertEquals("COMPLETED", status());
  }

  @Test
  void simultaneousSavesReturnOneReport() throws Exception {
    java.util.concurrent.ExecutorService executor = java.util.concurrent.Executors.newFixedThreadPool(2);
    java.util.concurrent.CountDownLatch start = new java.util.concurrent.CountDownLatch(1);
    java.util.concurrent.Callable<ExperienceReport> save = () -> {
      start.await();
      return service.saveGeneratedReport(request("owner"), generated(101L));
    };
    try {
      java.util.concurrent.Future<ExperienceReport> first = executor.submit(save);
      java.util.concurrent.Future<ExperienceReport> second = executor.submit(save);
      start.countDown();
      assertEquals(first.get(15, java.util.concurrent.TimeUnit.SECONDS).getReportId(),
          second.get(15, java.util.concurrent.TimeUnit.SECONDS).getReportId());
      assertEquals(1, count());
      assertEquals("COMPLETED", status());
    } finally {
      executor.shutdownNow();
      assertTrue(executor.awaitTermination(5, java.util.concurrent.TimeUnit.SECONDS));
    }
  }

  private int count() {
    return jdbc.queryForObject("SELECT COUNT(*) FROM experience_report", Integer.class);
  }

  private String status() {
    return jdbc.queryForObject("SELECT status FROM experience WHERE experience_id = 1", String.class);
  }

  private ReportGenerationRequest request(String user) {
    ReportGenerationRequest request = new ReportGenerationRequest();
    request.setExperienceId(1L);
    request.setLoginUserId(user);
    return request;
  }

  private GeneratedReport generated(Long evidenceId) {
    ReportFinding finding = new ReportFinding();
    finding.setDescription("공간 준비 계획");
    finding.setEvidenceQuestionIds(Collections.singletonList(evidenceId));
    GeneratedReport generated = new GeneratedReport();
    generated.setPreparedPoints(Collections.singletonList(finding));
    return generated;
  }
}
