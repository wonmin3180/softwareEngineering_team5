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
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Collections;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mybatis.jpetstore.ai.ReportAiClient;
import org.mybatis.jpetstore.ai.ReportGenerationException;
import org.mybatis.jpetstore.ai.StubReportAiClient;
import org.mybatis.jpetstore.domain.ExperienceReport;
import org.mybatis.jpetstore.dto.GeneratedReport;
import org.mybatis.jpetstore.dto.ReportGenerationContext;
import org.mybatis.jpetstore.mapper.ReportMapper;
import org.mybatis.jpetstore.validator.AiReportValidator;
import org.mybatis.jpetstore.validator.ReportContextValidator;
import org.springframework.transaction.support.TransactionSynchronizationManager;

class ReportGenerationServiceTest {
  private ReportMapper mapper;
  private ReportContextProvider provider;
  private ReportService persistence;
  private ReportAiClient ai;
  private ReportGenerationService service;
  private ReportGenerationContext context;

  @BeforeEach
  void setUp() {
    mapper = mock(ReportMapper.class);
    provider = mock(ReportContextProvider.class);
    persistence = mock(ReportService.class);
    ai = mock(ReportAiClient.class);
    context = ReportTestFixtures.context(3);
    when(provider.loadOwnedContext(1L, "owner")).thenReturn(context);
    service = new ReportGenerationService(mapper, provider, ai, persistence);
  }

  @Test
  void forwardsValidatedReportToPersistence() {
    GeneratedReport generated = new StubReportAiClient().generateReport(context);
    ExperienceReport saved = new ExperienceReport();
    saved.setReportId(50L);
    when(ai.generateReport(context)).thenReturn(generated);
    when(persistence.saveGeneratedReport(any(), same(generated))).thenReturn(saved);
    assertSame(saved, service.generateAndSaveReport(ReportTestFixtures.request()));
    verify(persistence).saveGeneratedReport(
        argThat(r -> r.getExperienceId().equals(1L) && r.getLoginUserId().equals("owner")), same(generated));
  }

  @Test
  void existingReportSkipsContextAndAi() {
    ExperienceReport existing = new ExperienceReport();
    when(mapper.findByExperienceIdAndUserId(1L, "owner")).thenReturn(existing);
    assertSame(existing, service.generateAndSaveReport(ReportTestFixtures.request()));
    verifyNoInteractions(provider, ai, persistence);
  }

  @Test
  void unauthorizedContextNeverReachesAi() {
    when(provider.loadOwnedContext(1L, "owner")).thenThrow(new IllegalArgumentException("not owned"));
    assertThrows(IllegalArgumentException.class, () -> service.generateAndSaveReport(ReportTestFixtures.request()));
    verifyNoInteractions(ai, persistence);
  }

  @Test
  void incompleteAnswersNeverReachAi() {
    context.getTurns().remove(0);
    assertThrows(IllegalArgumentException.class, () -> service.generateAndSaveReport(ReportTestFixtures.request()));
    verifyNoInteractions(ai, persistence);
  }

  @Test
  void duplicatedPositionNeverReachesAi() {
    context.getTurns().get(1).setQuestionNumber(1);
    assertThrows(IllegalArgumentException.class, () -> service.generateAndSaveReport(ReportTestFixtures.request()));
    verifyNoInteractions(ai, persistence);
  }

  @Test
  void duplicatedQuestionIdNeverReachesAi() {
    context.getTurns().get(1).setQuestionId(101L);
    assertThrows(IllegalArgumentException.class, () -> service.generateAndSaveReport(ReportTestFixtures.request()));
    verifyNoInteractions(ai, persistence);
  }

  @Test
  void mismatchedExperienceNeverReachesAi() {
    context.setExperienceId(2L);
    assertThrows(IllegalArgumentException.class, () -> service.generateAndSaveReport(ReportTestFixtures.request()));
    verifyNoInteractions(ai, persistence);
  }

  @Test
  void missingPetTypeNeverReachesAi() {
    context.setHasExistingPet(true);
    assertThrows(IllegalArgumentException.class, () -> service.generateAndSaveReport(ReportTestFixtures.request()));
    verifyNoInteractions(ai, persistence);
  }

  @Test
  void timeoutPreservesCodeAndDoesNotSave() {
    when(ai.generateReport(context))
        .thenThrow(new ReportGenerationException(ReportGenerationException.Code.AI_TIMEOUT, "timeout"));
    ReportGenerationException error = assertThrows(ReportGenerationException.class,
        () -> service.generateAndSaveReport(ReportTestFixtures.request()));
    assertEquals(ReportGenerationException.Code.AI_TIMEOUT, error.getCode());
    verifyNoInteractions(persistence);
  }

  @Test
  void foreignEvidenceIsRejectedBeforeSaving() {
    GeneratedReport generated = new StubReportAiClient().generateReport(context);
    generated.getImprovementPoints().get(0).setEvidenceQuestionIds(Collections.singletonList(999L));
    when(ai.generateReport(context)).thenReturn(generated);
    ReportGenerationException error = assertThrows(ReportGenerationException.class,
        () -> service.generateAndSaveReport(ReportTestFixtures.request()));
    assertEquals(ReportGenerationException.Code.AI_INVALID_RESPONSE, error.getCode());
    verifyNoInteractions(persistence);
  }

  @Test
  void sevenDaysAndReversedAnswersUseActualLastQuestionId() {
    ReportGenerationContext sevenDays = ReportTestFixtures.context(7);
    sevenDays.setCareMaterials(new CareMaterialCatalog().forProduct("FI-SW-02", "FISH"));
    for (int i = 0; i < sevenDays.getTurns().size(); i++) {
      sevenDays.getTurns().get(i).setQuestionId(900L + i);
      if (i % 4 == 0) {
        sevenDays.getTurns().get(i).setAnswerType("choice");
        sevenDays.getTurns().get(i).setAnswerText("사진과 영상을 비교할게");
      }
    }
    Collections.reverse(sevenDays.getTurns());
    java.util.Set<Long> ids = new ReportContextValidator().validate(sevenDays, 1L);
    GeneratedReport report = new StubReportAiClient().generateReport(sevenDays);
    new AiReportValidator().validate(report, ids);
    assertEquals(7, report.getPreparedPoints().size());
    for (int day = 0; day < 7; day++) {
      assertEquals(Collections.singletonList(900L + 4 * day),
          report.getPreparedPoints().get(day).getEvidenceQuestionIds());
      assertFalse(report.getPreparedPoints().get(day).getDescription().contains("돌봄"));
    }
    assertEquals(Collections.singletonList(927L), report.getImprovementPoints().get(0).getEvidenceQuestionIds());
    assertTrue(report.getImprovementPoints().get(0).getDescription().contains(sevenDays.getPetName()));
  }

  @Test
  void doesNotInventStrengthsFromAmbiguousFreeText() {
    context.getTurns().forEach(turn -> turn.setAnswerText("글쎄"));
    GeneratedReport report = new StubReportAiClient().generateReport(context);
    assertTrue(report.getPreparedPoints().isEmpty());
    assertFalse(report.getImprovementPoints().isEmpty());
  }

  @Test
  void invalidResponseModeDoesNotSave() {
    service = new ReportGenerationService(mapper, provider,
        new StubReportAiClient(StubReportAiClient.Mode.INVALID_RESPONSE), persistence);
    ReportGenerationException error = assertThrows(ReportGenerationException.class,
        () -> service.generateAndSaveReport(ReportTestFixtures.request()));
    assertEquals(ReportGenerationException.Code.AI_INVALID_RESPONSE, error.getCode());
    verifyNoInteractions(persistence);
  }

  @Test
  void preventsAiCallInsideCallerTransaction() {
    TransactionSynchronizationManager.setActualTransactionActive(true);
    try {
      assertThrows(IllegalStateException.class, () -> service.generateAndSaveReport(ReportTestFixtures.request()));
      verifyNoInteractions(mapper, provider, ai, persistence);
    } finally {
      TransactionSynchronizationManager.setActualTransactionActive(false);
    }
  }
}
