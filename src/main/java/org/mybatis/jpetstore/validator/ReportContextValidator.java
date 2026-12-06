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
import java.util.Set;

import org.mybatis.jpetstore.dto.PreviousTurn;
import org.mybatis.jpetstore.dto.ReportGenerationContext;

/** Checks the complete server-loaded snapshot before any AI call. */
public class ReportContextValidator {
  public Set<Long> validate(ReportGenerationContext context, Long requestedExperienceId) {
    if (context == null || requestedExperienceId == null
        || !requestedExperienceId.equals(context.getExperienceId())) {
      throw new IllegalArgumentException("요청과 리포트 체험 정보가 일치하지 않습니다.");
    }
    if (blank(context.getItemId()) || blank(context.getAnimalName()) || blank(context.getPetName())) {
      throw new IllegalArgumentException("상품과 동물 정보가 필요합니다.");
    }
    if (context.getTotalDays() != 3 && context.getTotalDays() != 7) {
      throw new IllegalArgumentException("체험 기간은 3일 또는 7일이어야 합니다.");
    }
    if (context.getMonthlyBudget() == null || context.getMonthlyBudget() < 0
        || blank(context.getAbsenceRange()) || context.getHasExistingPet() == null
        || (Boolean.TRUE.equals(context.getHasExistingPet()) && blank(context.getExistingPetType()))) {
      throw new IllegalArgumentException("체험 설정이 올바르지 않습니다.");
    }
    if (context.getTurns() == null || context.getTurns().size() != context.getTotalDays() * 4) {
      throw new IllegalArgumentException("모든 문항에 제출한 답변이 필요합니다.");
    }
    Set<Long> ids = new HashSet<>();
    Set<Integer> positions = new HashSet<>();
    for (PreviousTurn turn : context.getTurns()) {
      if (turn == null || turn.getQuestionId() == null || turn.getQuestionId() <= 0
          || turn.getDayNumber() < 1 || turn.getDayNumber() > context.getTotalDays()
          || turn.getQuestionNumber() < 1 || turn.getQuestionNumber() > 4
          || blank(turn.getQuestionText()) || blank(turn.getAnswerText())
          || (!"choice".equals(turn.getAnswerType()) && !"text".equals(turn.getAnswerType()))) {
        throw new IllegalArgumentException("저장된 문답 형식이 올바르지 않습니다.");
      }
      if (!ids.add(turn.getQuestionId())
          || !positions.add((turn.getDayNumber() - 1) * 4 + turn.getQuestionNumber())) {
        throw new IllegalArgumentException("문답 식별자 또는 일차·문항이 중복됩니다.");
      }
    }
    return ids;
  }

  private boolean blank(String value) { return value == null || value.trim().isEmpty(); }
}
