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
import java.util.Map;
import java.util.Set;

import javax.sql.DataSource;

import org.mybatis.jpetstore.dto.PreviousTurn;
import org.mybatis.jpetstore.dto.ReportGenerationContext;
import org.mybatis.jpetstore.validator.ReportContextValidator;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

public class DatabaseReportAdapter implements ReportExperienceGateway, ReportContextProvider {
  private final JdbcTemplate jdbc;
  private final TransactionTemplate transaction;

  public DatabaseReportAdapter(DataSource source, PlatformTransactionManager manager) {
    jdbc = new JdbcTemplate(source);
    transaction = new TransactionTemplate(manager);
  }

  public void lockOwnedExperience(Long id, String user) {
    if (user == null || user.trim().isEmpty() || jdbc
        .queryForList("SELECT experience_id FROM experience WHERE experience_id=? AND user_id=? FOR UPDATE", id, user)
        .isEmpty()) {
      throw new IllegalArgumentException("체험을 찾을 수 없습니다.");
    }
  }

  public ReportGenerationContext loadOwnedContext(Long id, String user) {
    return transaction.execute(status -> {
      lockOwnedExperience(id, user);
      return snapshot(id, user);
    });
  }

  public Set<Long> requireCompleteAnswerIds(Long id, String user) {
    return new ReportContextValidator().validate(snapshot(id, user), id);
  }

  private ReportGenerationContext snapshot(Long id, String user) {
    List<Map<String, Object>> rows = jdbc.queryForList(
        "SELECT e.*, p.name AS animal_name, p.productid AS product_id, p.category AS category_id FROM experience e JOIN item i ON i.itemid=e.item_id "
            + "JOIN product p ON p.productid=i.productid WHERE e.experience_id=? AND e.user_id=?",
        id, user);
    if (rows.size() != 1) {
      throw new IllegalArgumentException("체험을 찾을 수 없습니다.");
    }
    Map<String, Object> row = rows.get(0);
    if (!"REPORT_PENDING".equals(row.get("STATUS")) && !"REPORT_FAILED".equals(row.get("STATUS"))) {
      throw new IllegalArgumentException("리포트 생성 가능한 상태가 아닙니다.");
    }
    int days = ((Number) row.get("TOTAL_DAYS")).intValue();
    if (((Number) row.get("CURRENT_DAY")).intValue() != days || ((Number) row.get("QUESTION_NUMBER")).intValue() != 4) {
      throw new IllegalArgumentException("마지막 문항까지 완료해야 합니다.");
    }
    ReportGenerationContext context = new ReportGenerationContext();
    context.setExperienceId(id);
    context.setItemId((String) row.get("ITEM_ID"));
    context.setAnimalName((String) row.get("ANIMAL_NAME"));
    context.setPetName((String) row.get("PET_NAME"));
    context.setCategoryId((String) row.get("CATEGORY_ID"));
    context.setTotalDays(days);
    context.setMonthlyBudget(((Number) row.get("MONTHLY_BUDGET")).intValue());
    context.setAbsenceRange((String) row.get("ABSENCE_RANGE"));
    context.setHasExistingPet((Boolean) row.get("HAS_EXISTING_PET"));
    context.setExistingPetType((String) row.get("EXISTING_PET_TYPE"));
    CareMaterialCatalog catalog = new CareMaterialCatalog();
    String productId = (String) row.get("PRODUCT_ID");
    context.setCareMaterials(days == 3 ? catalog.forDay(productId, context.getCategoryId(), days)
        : catalog.forProduct(productId, context.getCategoryId()));
    context.setTurns(jdbc.query(
        "SELECT q.*, a.answer_text FROM experience_question q JOIN experience_answer a "
            + "ON a.question_id=q.question_id WHERE q.experience_id=? ORDER BY q.day_number,q.question_number",
        (rs, index) -> {
          PreviousTurn turn = new PreviousTurn();
          turn.setQuestionId(rs.getLong("question_id"));
          turn.setDayNumber(rs.getInt("day_number"));
          turn.setQuestionNumber(rs.getInt("question_number"));
          turn.setQuestionText(rs.getString("question_text"));
          turn.setAnswerType(rs.getString("answer_type"));
          turn.setAnswerText(rs.getString("answer_text"));
          return turn;
        }, id));
    new ReportContextValidator().validate(context, id);
    return context;
  }

  public void markCompleted(Long id, String user) {
    if (jdbc.update("UPDATE experience SET status='COMPLETED', active_slot=experience_id "
        + "WHERE experience_id=? AND user_id=? AND status IN ('REPORT_PENDING','REPORT_FAILED')", id, user) != 1) {
      throw new IllegalStateException("리포트 완료 상태 변경에 실패했습니다.");
    }
  }
}
