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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.mybatis.jpetstore.dto.GeneratedReport;
import org.mybatis.jpetstore.dto.PreviousTurn;
import org.mybatis.jpetstore.dto.ReportFinding;
import org.mybatis.jpetstore.support.PetNameText;
import org.mybatis.jpetstore.support.PreparedPoints;

/** One chronological transcript for the daily summary, report and its evidence. */
public final class ReportPresentation {
  private ReportPresentation() {
  }

  public static PreviousTurn savedTurn(Map<String, Object> row, PetNameText pet) {
    PreviousTurn turn = new PreviousTurn();
    turn.setQuestionId(((Number) row.get("questionId")).longValue());
    turn.setDayNumber(((Number) row.get("dayNumber")).intValue());
    turn.setQuestionNumber(((Number) row.get("questionNumber")).intValue());
    turn.setQuestionText(pet.question((String) row.get("questionText")));
    turn.setAnswerType((String) row.get("answerType"));
    turn.setAnswerText((String) row.get("answerText"));
    return turn;
  }

  public static Map<String, Object> model(GeneratedReport content, List<PreviousTurn> turns, String sprite) {
    Map<Long, PreviousTurn> byId = new LinkedHashMap<>();
    for (PreviousTurn turn : turns) {
      byId.put(turn.getQuestionId(), turn);
    }
    // Older saved reports may have no prepared points. Never rewrite them or call AI when viewing.
    List<ReportFinding> prepared = content.getPreparedPoints();
    if (prepared.isEmpty()) {
      prepared = PreparedPoints.fromChoices(turns, "tiger-shark".equals(sprite) || "snake".equals(sprite));
    }
    Map<String, Object> attributes = new LinkedHashMap<>();
    attributes.put("answers", turns);
    attributes.put("answerCount", turns.size());
    attributes.put("preparedPoints", findings(prepared, byId));
    attributes.put("followUps", findings(content.getImprovementPoints(), byId));
    return attributes;
  }

  private static List<Map<String, Object>> findings(List<ReportFinding> findings, Map<Long, PreviousTurn> byId) {
    List<Map<String, Object>> result = new ArrayList<>();
    for (ReportFinding finding : findings) {
      List<Long> ids = finding.getEvidenceQuestionIds();
      if (!byId.keySet().containsAll(ids)) {
        throw new IllegalStateException("리포트 근거에 해당하는 저장 문답을 찾을 수 없습니다.");
      }
      // Use the transcript's order even if the model listed its references out of order.
      List<PreviousTurn> evidence = new ArrayList<>();
      for (PreviousTurn turn : byId.values()) {
        if (ids.contains(turn.getQuestionId()))
          evidence.add(turn);
      }
      Map<String, Object> row = new LinkedHashMap<>();
      row.put("description", finding.getDescription());
      row.put("question", finding.getCheckQuestion());
      row.put("evidence", evidence);
      result.add(row);
    }
    return result;
  }
}
