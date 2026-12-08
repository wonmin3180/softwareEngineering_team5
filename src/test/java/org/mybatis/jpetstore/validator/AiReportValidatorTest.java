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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.mybatis.jpetstore.dto.GeneratedReport;
import org.mybatis.jpetstore.dto.ReportFinding;

class AiReportValidatorTest {

  private final AiReportValidator validator = new AiReportValidator();

  @Test
  void acceptsReportWithValidEvidence() {
    GeneratedReport report = validReport();

    assertDoesNotThrow(() -> validator.validate(report, answeredIds()));
  }

  @Test
  void rejectsEmptyReport() {
    GeneratedReport report = new GeneratedReport();

    assertThrows(IllegalStateException.class, () -> validator.validate(report, answeredIds()));
  }

  @Test
  void rejectsBlankDescription() {
    GeneratedReport report = validReport();
    report.getPreparedPoints().get(0).setDescription(" ");

    assertThrows(IllegalStateException.class, () -> validator.validate(report, answeredIds()));
  }

  @Test
  void rejectsImprovementWithoutCheckQuestion() {
    GeneratedReport report = validReport();
    report.getImprovementPoints().get(0).setCheckQuestion(null);

    assertThrows(IllegalStateException.class, () -> validator.validate(report, answeredIds()));
  }

  @Test
  void rejectsFindingWithoutEvidence() {
    GeneratedReport report = validReport();
    report.getPreparedPoints().get(0).setEvidenceQuestionIds(Collections.emptyList());

    assertThrows(IllegalStateException.class, () -> validator.validate(report, answeredIds()));
  }

  @Test
  void rejectsEvidenceOutsideAnsweredQuestions() {
    GeneratedReport report = validReport();
    report.getImprovementPoints().get(0).setEvidenceQuestionIds(Arrays.asList(999L));

    assertThrows(IllegalStateException.class, () -> validator.validate(report, answeredIds()));
  }

  @Test
  void rejectsDuplicateEvidenceWithinFinding() {
    GeneratedReport report = validReport();
    report.getPreparedPoints().get(0).setEvidenceQuestionIds(Arrays.asList(101L, 101L));

    assertThrows(IllegalStateException.class, () -> validator.validate(report, answeredIds()));
  }

  @Test
  void acceptsReportWithOnlyPreparedPoints() {
    GeneratedReport report = validReport();
    report.setImprovementPoints(Collections.emptyList());

    assertDoesNotThrow(() -> validator.validate(report, answeredIds()));
  }

  private Set<Long> answeredIds() {
    return new HashSet<>(Arrays.asList(101L, 102L));
  }

  private GeneratedReport validReport() {
    ReportFinding prepared = new ReportFinding();
    prepared.setDescription("첫 적응을 위한 생활 공간을 준비할 계획이 있어요.");
    prepared.setEvidenceQuestionIds(Arrays.asList(101L));

    ReportFinding improvement = new ReportFinding();
    improvement.setDescription("외출 중 돌봄을 도와줄 방법을 확인해야 해요.");
    improvement.setCheckQuestion("돌봄을 부탁할 사람과 시간을 정했나요?");
    improvement.setEvidenceQuestionIds(Arrays.asList(102L));

    GeneratedReport report = new GeneratedReport();
    report.setPreparedPoints(Arrays.asList(prepared));
    report.setImprovementPoints(Arrays.asList(improvement));

    return report;
  }
}