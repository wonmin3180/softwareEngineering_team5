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

import java.util.Objects;
import java.util.Set;

import org.mybatis.jpetstore.ai.ReportAiClient;
import org.mybatis.jpetstore.ai.ReportGenerationException;
import org.mybatis.jpetstore.domain.ExperienceReport;
import org.mybatis.jpetstore.dto.GeneratedReport;
import org.mybatis.jpetstore.dto.ReportGenerationContext;
import org.mybatis.jpetstore.dto.ReportGenerationRequest;
import org.mybatis.jpetstore.mapper.ReportMapper;
import org.mybatis.jpetstore.validator.AiReportValidator;
import org.mybatis.jpetstore.validator.ReportContextValidator;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Server-side generation entry point. No @Service until Backend 1 adapters exist.
 * Call AFTER the answer-save transaction commits, including on retries.
 */
public class ReportGenerationService {
  private final ReportMapper mapper;
  private final ReportContextProvider contextProvider;
  private final ReportAiClient aiClient;
  private final ReportService reportService;
  private final ReportContextValidator contextValidator = new ReportContextValidator();
  private final AiReportValidator reportValidator = new AiReportValidator();

  public ReportGenerationService(ReportMapper mapper, ReportContextProvider contextProvider,
      ReportAiClient aiClient, ReportService reportService) {
    this.mapper = Objects.requireNonNull(mapper);
    this.contextProvider = Objects.requireNonNull(contextProvider);
    this.aiClient = Objects.requireNonNull(aiClient);
    this.reportService = Objects.requireNonNull(reportService);
  }

  public ExperienceReport generateAndSaveReport(ReportGenerationRequest request) {
    if (request == null || request.getExperienceId() == null || request.getExperienceId() <= 0
        || request.getLoginUserId() == null || request.getLoginUserId().trim().isEmpty()) {
      throw new IllegalArgumentException("체험 ID와 로그인 회원 정보가 필요합니다.");
    }
    if (TransactionSynchronizationManager.isActualTransactionActive()) {
      throw new IllegalStateException("답변 저장 트랜잭션이 끝난 뒤 리포트를 생성해야 합니다.");
    }
    // Copy trusted identifiers so client/provider code cannot change the save target.
    ReportGenerationRequest saveRequest = new ReportGenerationRequest();
    saveRequest.setExperienceId(request.getExperienceId());
    saveRequest.setLoginUserId(request.getLoginUserId());

    ExperienceReport existing = mapper.findByExperienceIdAndUserId(
        saveRequest.getExperienceId(), saveRequest.getLoginUserId());
    if (existing != null) {
      return existing;
    }

    ReportGenerationContext context = contextProvider.loadOwnedContext(
        saveRequest.getExperienceId(), saveRequest.getLoginUserId());
    Set<Long> answerIds = contextValidator.validate(context, saveRequest.getExperienceId());
    GeneratedReport report;
    try {
      report = aiClient.generateReport(context);
    } catch (ReportGenerationException e) {
      throw e;
    } catch (RuntimeException e) {
      throw new ReportGenerationException(ReportGenerationException.Code.AI_UNAVAILABLE,
          "리포트 생성 호출에 실패했습니다.", e);
    }
    try {
      reportValidator.validate(report, answerIds);
    } catch (IllegalStateException e) {
      throw new ReportGenerationException(ReportGenerationException.Code.AI_INVALID_RESPONSE,
          "생성된 리포트 형식이나 답변 근거가 올바르지 않습니다.", e);
    }
    // This method opens a short transaction and rechecks current DB ownership/readiness.
    return reportService.saveGeneratedReport(saveRequest, report);
  }
}
