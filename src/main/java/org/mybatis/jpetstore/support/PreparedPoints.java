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
package org.mybatis.jpetstore.support;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import org.mybatis.jpetstore.dto.PreviousTurn;
import org.mybatis.jpetstore.dto.ReportFinding;
import org.mybatis.jpetstore.dto.ReportGenerationContext;

/** A submitted scenario choice proves a decision in the simulation, not real-world readiness. */
public final class PreparedPoints {
  private static final String[] CARE = { "첫 만남에서 낯선 환경에 적응하도록 도울 방법을 골랐어요.", "귀가가 늦어질 때 평소 돌봄을 이어 갈 방법을 정했어요.",
      "평소와 다른 모습에서 어떤 단서부터 살펴볼지 골랐어요.", "봄이 되면 생활 환경에서 어떤 점을 살필지 정했어요.", "여름에 달라진 환경에 맞춰 일과를 조정할 방법을 골랐어요.",
      "가을철 생활 리듬에 맞춰 먼저 바꿀 일을 골랐어요.", "겨울에 달라진 생활 환경에서 먼저 살펴볼 일을 정했어요." };
  private static final String[] OBSERVATION = { "첫 만남에서 어떤 모습부터 관찰할지 골랐어요.", "관찰 시간이 늦어졌을 때 놓친 장면을 살펴볼 방법을 정했어요.",
      "어제와 다르게 보이는 모습을 비교할 방법을 골랐어요.", "봄철 관찰을 어디서 시작할지 정했어요.", "여름에 잘 보이지 않는 모습을 다른 방법으로 살펴보기로 했어요.",
      "가을에 함께 관찰할 기록을 고르고 비교할 방법을 생각했어요.", "겨울에 관찰 화면이 멈췄을 때 활용할 기록을 골랐어요." };

  private PreparedPoints() {
  }

  public static boolean isObservation(ReportGenerationContext context) {
    return context.getCareMaterials().stream()
        .anyMatch(m -> "FI-SW-02".equals(m.getSpeciesKey()) || "RP-SN-01".equals(m.getSpeciesKey()));
  }

  // These are previously offered actions, not inferences about unstructured user input.
  private static String summary(PreviousTurn turn, String general) {
    String choice = turn.getAnswerText().trim();
    if (turn.getDayNumber() == 1) {
      switch (choice) {
        case "조용한 방 한쪽을 비워 둘게":
        case "짐이 오가지 않는 방을 비워 둘게":
        case "빗소리가 작은 안쪽 방을 열어 둘게":
          return "새 환경에 천천히 적응할 수 있도록 조용한 방을 내주기로 했어요.";
        case "이동장 앞을 넓게 비워 둘게":
        case "이동장 주변부터 정리할게":
          return "스스로 주변을 탐색하고 돌아올 수 있게 이동장 앞의 동선을 고려했어요.";
        case "근처의 큰 소리를 줄일게":
          return "새 환경에 적응하는 동안 주변 소음을 줄일 방법을 생각했어요.";
        default:
          return general;
      }
    }
    if (turn.getDayNumber() == 2) {
      if ("익숙한 사람에게 잠깐 들러 달라고 할게".equals(choice))
        return "귀가가 늦어도 돌봄이 이어지도록 익숙한 사람에게 도움을 청하는 방법을 골랐어요.";
      if ("일정을 조정해서 평소 시간에 들를게".equals(choice))
        return "평소 돌봄 시간을 지키기 위해 외출 일정을 조정하는 방법을 생각했어요.";
      if (choice.endsWith("시간을 외출 전으로 옮길게"))
        return "늦은 귀가로 돌봄을 거르지 않도록 외출 전에 시간을 내기로 했어요.";
    }
    return general;
  }

  // The UI displays each original question and selected action beside its short summary.
  // Never infer a strength from an arbitrary free-text answer or from an unanswered position.
  public static List<ReportFinding> fromChoices(List<PreviousTurn> turns, boolean observation) {
    String[] topics = observation ? OBSERVATION : CARE;
    List<ReportFinding> findings = new ArrayList<>();
    turns.stream().filter(t -> t.getQuestionNumber() == 1 && "choice".equals(t.getAnswerType()))
        .filter(t -> t.getDayNumber() >= 1 && t.getDayNumber() <= topics.length)
        .filter(t -> t.getQuestionId() != null && t.getAnswerText() != null && !t.getAnswerText().trim().isEmpty())
        .sorted(Comparator.comparingInt(PreviousTurn::getDayNumber)).forEach(t -> {
          ReportFinding point = new ReportFinding();
          String topic = topics[t.getDayNumber() - 1];
          point.setDescription(observation ? topic : summary(t, topic));
          point.setEvidenceQuestionIds(Collections.singletonList(t.getQuestionId()));
          findings.add(point);
        });
    return findings;
  }
}
