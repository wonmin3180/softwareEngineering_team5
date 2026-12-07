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

import java.util.ArrayList;
import java.util.List;

import org.mybatis.jpetstore.dto.PreviousTurn;
import org.mybatis.jpetstore.dto.ReportGenerationContext;
import org.mybatis.jpetstore.dto.ReportGenerationRequest;

final class ReportTestFixtures {
  private ReportTestFixtures() {
  }

  static ReportGenerationRequest request() {
    ReportGenerationRequest request = new ReportGenerationRequest();
    request.setExperienceId(1L);
    request.setLoginUserId("owner");
    return request;
  }

  static ReportGenerationContext context(int days) {
    ReportGenerationContext context = new ReportGenerationContext();
    context.setExperienceId(1L);
    context.setItemId("EST-1");
    context.setAnimalName("테스트 동물");
    context.setPetName("사용자가 지은 이름");
    context.setTotalDays(days);
    context.setMonthlyBudget(100000);
    context.setAbsenceRange("TEST_RANGE");
    context.setHasExistingPet(false);
    List<PreviousTurn> turns = new ArrayList<>();
    for (int i = 0; i < days * 4; i++) {
      PreviousTurn turn = new PreviousTurn();
      turn.setQuestionId(101L + i);
      turn.setDayNumber(i / 4 + 1);
      turn.setQuestionNumber(i % 4 + 1);
      turn.setQuestionText("돌봄을 어떻게 준비할까요?");
      turn.setAnswerType("text");
      turn.setAnswerText("준비할 사항을 확인하겠습니다. " + i);
      turns.add(turn);
    }
    context.setTurns(turns);
    return context;
  }
}
