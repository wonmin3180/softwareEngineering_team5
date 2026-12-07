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
import org.mybatis.jpetstore.support.PreparedPoints;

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
    boolean specialAnimal = PreparedPoints.isSpecialAnimal(context);
    if (specialAnimal) {
      finding.setDescription(context.getPetName() + "의 가상 체험에서 선택한 대응 중 더 알아볼 부분을 정리해 보세요.");
      finding.setCheckQuestion("마지막 답변에서 아직 정하지 못했거나 추가로 확인할 점은 무엇인가요?");
    } else if (last.getDayNumber() == 7) {
      finding.setDescription(context.getPetName() + "의 겨울철 생활 환경을 다시 살펴보세요.");
      finding.setCheckQuestion("비슷한 겨울날에도 같은 방법을 쓰려면 어떤 조건이 필요할까요?");
    } else {
      finding.setDescription(context.getPetName() + "의 평소 모습과 달라진 점을 비교할 기준을 생각해 보세요.");
      finding.setCheckQuestion("작은 변화를 알아차릴 수 있도록 평소에 어떤 모습을 기록해 둘까요?");
    }
    finding.setEvidenceQuestionIds(Collections.singletonList(last.getQuestionId()));
    GeneratedReport report = new GeneratedReport();
    report.setPreparedPoints(PreparedPoints.fromChoices(context.getTurns(), specialAnimal));
    report.setImprovementPoints(Collections.singletonList(finding));
    return report;
  }
}
