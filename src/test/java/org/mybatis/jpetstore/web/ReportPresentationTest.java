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
package org.mybatis.jpetstore.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.mybatis.jpetstore.dto.GeneratedReport;
import org.mybatis.jpetstore.dto.PreviousTurn;
import org.mybatis.jpetstore.dto.ReportFinding;
import org.mybatis.jpetstore.support.PetNameText;

class ReportPresentationTest {
  @Test
  void includesQuestionsAndAnswersInChronologicalOrderEvenForReorderedEvidence() {
    PreviousTurn first = saved(81, 1, "안녕, 나는 보리! 어디서 날 기다릴래?", "담요 옆에서 기다릴게");
    PreviousTurn second = saved(106, 2, "어떤 소리가 나면 자리를 옮길래?", "<문>이 열릴 때 & 닫힐 때");
    GeneratedReport report = new GeneratedReport();
    ReportFinding prepared = new ReportFinding();
    prepared.setDescription("첫날 쉴 장소를 정했어요.");
    prepared.setEvidenceQuestionIds(Arrays.asList(106L, 81L));
    report.setPreparedPoints(Collections.singletonList(prepared));
    ReportFinding followUp = new ReportFinding();
    followUp.setCheckQuestion("문에서 떨어진 자리는 어디인가요?");
    followUp.setEvidenceQuestionIds(Collections.singletonList(106L));
    report.setImprovementPoints(Collections.singletonList(followUp));

    List<PreviousTurn> turns = Arrays.asList(first, second);
    Map<String, Object> model = ReportPresentation.model(report, turns, "ginger-cat");
    assertThat(model.get("answers")).isEqualTo(turns);
    assertThat(model.get("answerCount")).isEqualTo(2);
    assertThat(first.getQuestionText()).isEqualTo("어디서 날 기다릴래?");
    assertThat(second.getAnswerText()).isEqualTo("<문>이 열릴 때 & 닫힐 때");
    assertThat(firstFinding(model, "preparedPoints").get("description")).isEqualTo(prepared.getDescription());
    assertThat(firstFinding(model, "preparedPoints").get("evidence")).isEqualTo(turns);
    assertThat(firstFinding(model, "followUps").get("question")).isEqualTo(followUp.getCheckQuestion());
    assertThat(firstFinding(model, "followUps").get("evidence")).isEqualTo(Collections.singletonList(second));
  }

  @Test
  void eveningSummaryFollowsTheChosenAction() {
    PreviousTurn choice = saved(23, 1, "오늘 저녁 산책은 어떻게 할까?", "익숙한 사람에게 잠깐 들러 달라고 할게");
    choice.setDayNumber(2);
    Map<String, Object> model = ReportPresentation.model(new GeneratedReport(), Collections.singletonList(choice),
        "retriever");
    assertThat(firstFinding(model, "preparedPoints").get("description").toString()).contains("익숙한 사람");
    choice.setAnswerText("일정을 조정해서 평소 시간에 들를게");
    model = ReportPresentation.model(new GeneratedReport(), Collections.singletonList(choice), "retriever");
    assertThat(firstFinding(model, "preparedPoints").get("description").toString()).contains("일정을 조정")
        .doesNotContain("익숙한 사람");
  }

  @Test
  void missingPreparedPointsUseOnlyRealChoicesWithoutEditingSavedReport() {
    GeneratedReport legacy = new GeneratedReport();
    PreviousTurn choice = saved(23, 1, "무엇을 비교해 볼래?", "등의 무늬를 사진과 대조할게");
    PreviousTurn text = saved(24, 2, "어떤 점이 다를까?", "몰라");
    Map<String, Object> model = ReportPresentation.model(legacy, Arrays.asList(choice, text), "snake");
    assertThat(firstFinding(model, "preparedPoints").get("evidence")).isEqualTo(Collections.singletonList(choice));
    assertThat(firstFinding(model, "preparedPoints").get("description").toString()).contains("대응 방법을 선택");
    assertThat(legacy.getPreparedPoints()).isEmpty();
    assertThat(ReportPresentation.model(legacy, Collections.singletonList(text), "snake").get("preparedPoints"))
        .isEqualTo(Collections.emptyList());
  }

  @Test
  void neverAttachesAnUnrelatedAnswerWhenEvidenceIsMissing() {
    GeneratedReport report = new GeneratedReport();
    ReportFinding prepared = new ReportFinding();
    prepared.setEvidenceQuestionIds(Collections.singletonList(99L));
    report.setPreparedPoints(Collections.singletonList(prepared));
    assertThatThrownBy(
        () -> ReportPresentation.model(report, Collections.singletonList(saved(44, 1, "어떤 곳에 쉴래?", "그늘")), "retriever"))
            .isInstanceOf(IllegalStateException.class);
  }

  private static Map<?, ?> firstFinding(Map<String, Object> model, String key) {
    return (Map<?, ?>) ((List<?>) model.get(key)).get(0);
  }

  private PreviousTurn saved(int id, int number, String question, String answer) {
    Map<String, Object> row = new HashMap<>();
    row.put("questionId", id);
    row.put("dayNumber", 1);
    row.put("questionNumber", number);
    row.put("questionText", question);
    row.put("answerType", number == 1 ? "choice" : "text");
    row.put("answerText", answer);
    return ReportPresentation.savedTurn(row, new PetNameText("보리", "CATS", false));
  }
}
