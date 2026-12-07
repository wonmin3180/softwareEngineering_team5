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
package org.mybatis.jpetstore.ai;

import java.util.Collections;

import org.mybatis.jpetstore.dto.GeneratedReport;
import org.mybatis.jpetstore.dto.PreviousTurn;
import org.mybatis.jpetstore.dto.ReportFinding;
import org.mybatis.jpetstore.dto.ReportGenerationContext;

/** Development fixture only: no medical, suitability or readiness assessment. */
public class StubReportAiClient implements ReportAiClient {

  public enum Mode {
    SUCCESS, TIMEOUT, INVALID_RESPONSE
  }

  private final Mode mode;

  public StubReportAiClient() {
    this(Mode.SUCCESS);
  }

  public StubReportAiClient(Mode mode) {
    this.mode = java.util.Objects.requireNonNull(mode);
  }

  @Override
  public GeneratedReport generateReport(ReportGenerationContext context) {
    if (mode == Mode.TIMEOUT) {
      throw new ReportGenerationException(ReportGenerationException.Code.AI_TIMEOUT, "테스트용 AI 응답 시간 초과");
    }
    if (mode == Mode.INVALID_RESPONSE) {
      return new GeneratedReport();
    }
    if (context == null || context.getTurns() == null || context.getTurns().isEmpty()) {
      throw new IllegalArgumentException("테스트 리포트에 사용할 문답이 필요합니다.");
    }
    // Choose the last position, independent of caller list order; no hard-coded IDs.
    PreviousTurn last = Collections.max(context.getTurns(), java.util.Comparator
        .comparingInt(PreviousTurn::getDayNumber).thenComparingInt(PreviousTurn::getQuestionNumber));
    ReportFinding finding = new ReportFinding();
    finding.setDescription("[테스트 리포트] " + context.getPetName() + "의 체험에서 작성한 답변: " + last.getAnswerText());
    boolean shark = context.getCareMaterials().stream()
        .anyMatch(material -> "FI-SW-02".equals(material.getSpeciesKey()));
    boolean snake = context.getCareMaterials().stream()
        .anyMatch(material -> "RP-SN-01".equals(material.getSpeciesKey()));
    if (snake) {
      finding.setCheckQuestion("야생동물센터의 다음 사진이나 영상에서 오늘의 기록과 무엇을 비교해 볼까요?");
    } else {
      finding.setCheckQuestion(shark ? "다음에 관찰센터를 찾으면 오늘의 기록과 무엇을 비교해 볼까요?" : "이 답변을 실제 돌봄에서 실행하려면 무엇을 더 확인해야 하나요?");
    }
    finding.setEvidenceQuestionIds(Collections.singletonList(last.getQuestionId()));
    GeneratedReport report = new GeneratedReport();
    report.setImprovementPoints(Collections.singletonList(finding));
    return report;
  }
}
