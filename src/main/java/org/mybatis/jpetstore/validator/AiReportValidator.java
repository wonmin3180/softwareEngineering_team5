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
package org.mybatis.jpetstore.validator;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.mybatis.jpetstore.dto.GeneratedReport;
import org.mybatis.jpetstore.dto.ReportFinding;

public class AiReportValidator {

  public void validate(GeneratedReport report, Set<Long> answeredQuestionIds) {

    if (report == null) {
      throw new IllegalStateException("생성된 리포트가 없습니다.");
    }

    if (answeredQuestionIds == null || answeredQuestionIds.isEmpty()) {
      throw new IllegalStateException("근거로 사용할 제출 답변이 없습니다.");
    }

    List<ReportFinding> preparedPoints = report.getPreparedPoints();
    List<ReportFinding> improvementPoints = report.getImprovementPoints();

    if (preparedPoints == null || improvementPoints == null) {
      throw new IllegalStateException("리포트 항목 목록이 없습니다.");
    }

    if (preparedPoints.isEmpty() && improvementPoints.isEmpty()) {
      throw new IllegalStateException("리포트에 분석 항목이 없습니다.");
    }

    for (ReportFinding finding : preparedPoints) {
      validateFinding(finding, false, answeredQuestionIds);
    }

    for (ReportFinding finding : improvementPoints) {
      validateFinding(finding, true, answeredQuestionIds);
    }
  }

  private void validateFinding(ReportFinding finding, boolean requiresCheckQuestion, Set<Long> answeredQuestionIds) {

    if (finding == null) {
      throw new IllegalStateException("비어 있는 리포트 항목이 있습니다.");
    }

    if (isBlank(finding.getDescription())) {
      throw new IllegalStateException("리포트 항목의 설명이 비어 있습니다.");
    }

    if (requiresCheckQuestion && isBlank(finding.getCheckQuestion())) {
      throw new IllegalStateException("보완할 점에 확인 질문이 필요합니다.");
    }

    List<Long> evidenceIds = finding.getEvidenceQuestionIds();

    if (evidenceIds == null || evidenceIds.isEmpty()) {
      throw new IllegalStateException("리포트 항목에 답변 근거가 필요합니다.");
    }

    Set<Long> seen = new HashSet<>();

    for (Long questionId : evidenceIds) {
      if (questionId == null || !answeredQuestionIds.contains(questionId)) {
        throw new IllegalStateException("해당 체험의 제출 답변이 아닌 근거가 포함되어 있습니다.");
      }

      if (!seen.add(questionId)) {
        throw new IllegalStateException("같은 항목에 중복된 답변 근거가 있습니다.");
      }
    }
  }

  private boolean isBlank(String value) {
    return value == null || value.trim().isEmpty();
  }
}