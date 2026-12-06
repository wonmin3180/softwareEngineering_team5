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

import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.mybatis.jpetstore.domain.ExperienceReport;
import org.mybatis.jpetstore.dto.GeneratedReport;
import org.mybatis.jpetstore.dto.ReportGenerationRequest;
import org.mybatis.jpetstore.mapper.ReportMapper;
import org.mybatis.jpetstore.support.ReportJsonConverter;
import org.mybatis.jpetstore.validator.AiReportValidator;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Persistence/query service. AI generation must finish BEFORE this service is called.
 * Register as a Spring bean only after Backend 1 provides ReportExperienceGateway.
 */
public class ReportService {

  private final ReportMapper mapper;
  private final ReportExperienceGateway experienceGateway;
  private final TransactionTemplate transaction;
  private final AiReportValidator validator = new AiReportValidator();
  private final ReportJsonConverter converter = new ReportJsonConverter();

  public ReportService(ReportMapper mapper, ReportExperienceGateway experienceGateway,
      PlatformTransactionManager transactionManager) {
    this.mapper = Objects.requireNonNull(mapper);
    this.experienceGateway = Objects.requireNonNull(experienceGateway);
    this.transaction = new TransactionTemplate(Objects.requireNonNull(transactionManager));
  }

  /**
   * Trusted internal call: user ID comes from the authenticated session; generated
   * content comes from the server AI client, not a public request body.
   */
  public ExperienceReport saveGeneratedReport(ReportGenerationRequest request, GeneratedReport generated) {
    if (request == null) {
      throw new IllegalArgumentException("리포트 저장 요청이 필요합니다.");
    }
    Long experienceId = request.getExperienceId();
    String userId = request.getLoginUserId();
    requireId(experienceId);
    requireUser(userId);

    return transaction.execute(status -> {
      // Serializes saves for one experience before testing for an existing report.
      experienceGateway.lockOwnedExperience(experienceId, userId);
      ExperienceReport existing = mapper.findByExperienceIdAndUserId(experienceId, userId);
      if (existing != null) {
        return existing;
      }

      Set<Long> answerIds = experienceGateway.requireCompleteAnswerIds(experienceId, userId);
      validator.validate(generated, answerIds);

      ExperienceReport report = new ExperienceReport();
      report.setExperienceId(experienceId);
      report.setPreparedPointsJson(converter.toJson(generated.getPreparedPoints()));
      report.setImprovementPointsJson(converter.toJson(generated.getImprovementPoints()));

      if (mapper.insertReport(report) != 1 || report.getReportId() == null) {
        throw new IllegalStateException("리포트를 저장하지 못했습니다.");
      }
      experienceGateway.markCompleted(experienceId, userId);
      ExperienceReport saved = mapper.findByReportIdAndUserId(report.getReportId(), userId);
      if (saved == null) {
        throw new IllegalStateException("저장한 리포트를 조회하지 못했습니다.");
      }
      return saved;
    });
  }

  public List<ExperienceReport> listReports(String loginUserId) {
    requireUser(loginUserId);
    return mapper.findAllByUserId(loginUserId);
  }

  /** Null means missing or non-owned; the future controller should map both to 404. */
  public ExperienceReport getReport(Long reportId, String loginUserId) {
    requireId(reportId);
    requireUser(loginUserId);
    return mapper.findByReportIdAndUserId(reportId, loginUserId);
  }

  public GeneratedReport getReportContent(Long reportId, String loginUserId) {
    ExperienceReport report = getReport(reportId, loginUserId);
    if (report == null) {
      return null;
    }
    GeneratedReport content = new GeneratedReport();
    content.setPreparedPoints(converter.fromJson(report.getPreparedPointsJson()));
    content.setImprovementPoints(converter.fromJson(report.getImprovementPointsJson()));
    return content;
  }

  private void requireUser(String userId) {
    if (userId == null || userId.trim().isEmpty()) {
      throw new IllegalArgumentException("로그인 회원 정보가 필요합니다.");
    }
  }

  private void requireId(Long id) {
    if (id == null || id <= 0) {
      throw new IllegalArgumentException("유효한 식별자가 필요합니다.");
    }
  }
}
