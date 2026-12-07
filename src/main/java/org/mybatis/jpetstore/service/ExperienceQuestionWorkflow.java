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

import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.HashMap;
import java.util.Map;

import javax.sql.DataSource;

import org.mybatis.jpetstore.dto.*;
import org.mybatis.jpetstore.mapper.ExperienceMapper;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ExperienceQuestionWorkflow {
  private final ExperienceMapper mapper;
  private final AiQuestionService ai;
  private final JdbcTemplate jdbc;
  private final TransactionTemplate tx;

  public ExperienceQuestionWorkflow(ExperienceMapper mapper, AiQuestionService ai, DataSource source,
      PlatformTransactionManager manager) {
    this.mapper = mapper;
    this.ai = ai;
    jdbc = new JdbcTemplate(source);
    tx = new TransactionTemplate(manager);
  }

  /** Returns false for a report stage; retries never modify an already served question. */
  public boolean generateIfPending(long id, String user, boolean retry) {
    owned(id, user); // Authorize even overlapping requests before returning.
    return GenerationGate.run("question:" + id, true, () -> generateExclusive(id, user, retry));
  }

  private boolean generateExclusive(long id, String user, boolean retry) {
    if (TransactionSynchronizationManager.isActualTransactionActive()) {
      throw new IllegalStateException("질문 생성은 트랜잭션 밖에서 호출해야 합니다.");
    }
    Map<String, Object> e = owned(id, user);
    String state = (String) e.get("status");
    if (!"QUESTION_PENDING".equals(state) && !(retry && "QUESTION_FAILED".equals(state))) {
      return state.startsWith("QUESTION_") || "AWAITING_ANSWER".equals(state) || "DAY_COMPLETE".equals(state);
    }
    int day = ((Number) e.get("currentDay")).intValue();
    int number = ((Number) e.get("questionNumber")).intValue();
    try {
      QuestionGenerationRequest input = new QuestionGenerationRequest();
      input.setExperienceId(id);
      input.setItemId((String) e.get("itemId"));
      input.setTotalDays(((Number) e.get("totalDays")).intValue());
      input.setDayNumber(day);
      input.setQuestionNumber(number);
      input.setPetName((String) e.get("petName"));
      input.setMonthlyBudget(((Number) e.get("monthlyBudget")).intValue());
      input.setAbsenceRange((String) e.get("absenceRange"));
      input.setHasExistingPet((Boolean) e.get("hasExistingPet"));
      input.setExistingPetType((String) e.get("existingPetType"));
      input.setPreviousTurns(jdbc.query(
          "SELECT q.*,a.answer_text FROM experience_question q JOIN experience_answer a ON a.question_id=q.question_id "
              + "WHERE q.experience_id=? ORDER BY q.day_number,q.question_number",
          (rs, i) -> {
            PreviousTurn t = new PreviousTurn();
            t.setQuestionId(rs.getLong("question_id"));
            t.setDayNumber(rs.getInt("day_number"));
            t.setQuestionNumber(rs.getInt("question_number"));
            t.setQuestionText(rs.getString("question_text"));
            t.setAnswerType(rs.getString("answer_type"));
            t.setAnswerText(rs.getString("answer_text"));
            return t;
          }, id));
      if (input.getPreviousTurns().size() != (day - 1) * 4 + number - 1) {
        throw new IllegalStateException("이전 문답이 완료되지 않았습니다.");
      }
      Map<String, Object> product = jdbc.queryForMap(
          "SELECT p.productid,p.category,p.name FROM item i JOIN product p ON p.productid=i.productid WHERE i.itemid=?",
          input.getItemId());
      input.setAnimalName((String) product.get("NAME"));
      input.setCategoryId((String) product.get("CATEGORY"));
      input.setProductId((String) product.get("PRODUCTID"));
      input.setCareMaterials(new CareMaterialCatalog().forDay(input.getProductId(), input.getCategoryId(), day));
      GeneratedQuestion generated = ai.generateQuestion(input);
      String options = new ObjectMapper().writeValueAsString(generated.getOptions());
      if (generated.getQuestionText().length() > 2000 || options.length() > 8000) {
        throw new IllegalStateException("질문 저장 길이를 초과했습니다.");
      }
      tx.execute(status -> {
        jdbc.queryForList("SELECT experience_id FROM experience WHERE experience_id=? AND user_id=? FOR UPDATE", id,
            user);
        Map<String, Object> latest = owned(id, user);
        if (((Number) latest.get("currentDay")).intValue() != day
            || ((Number) latest.get("questionNumber")).intValue() != number
            || (!"QUESTION_PENDING".equals(latest.get("status")) && !"QUESTION_FAILED".equals(latest.get("status"))))
          return null;
        if (mapper.findQuestion(id, day, number) == null) {
          Map<String, Object> question = new HashMap<>();
          question.put("experienceId", id);
          question.put("dayNumber", day);
          question.put("questionNumber", number);
          question.put("questionText", generated.getQuestionText());
          question.put("answerType", generated.getAnswerType());
          question.put("optionsJson", options);
          if (mapper.insertQuestion(question) != 1)
            throw new IllegalStateException("질문 저장 실패");
        }
        if (jdbc.update("UPDATE experience SET status='AWAITING_ANSWER' WHERE experience_id=? AND user_id=?", id,
            user) != 1)
          throw new IllegalStateException("질문 상태 변경 실패");
        return null;
      });
      return true;
    } catch (Exception error) {
      String diagnostic;
      if (error instanceof org.mybatis.jpetstore.ai.ReportGenerationException) {
        diagnostic = ((org.mybatis.jpetstore.ai.ReportGenerationException) error).getCode().name();
      } else {
        diagnostic = error.getClass().getSimpleName();
      }

      java.util.logging.Logger.getLogger(ExperienceQuestionWorkflow.class.getName())
          .warning("Question generation failed: category=" + diagnostic);

      tx.execute(status -> jdbc.update("UPDATE experience SET status='QUESTION_FAILED' "
          + "WHERE experience_id=? AND user_id=? AND current_day=? AND question_number=? "
          + "AND status IN ('QUESTION_PENDING','QUESTION_FAILED')", id, user, day, number));

      throw new IllegalStateException("질문을 생성하지 못했습니다. 재시도해 주세요.");
    }
  }

  private Map<String, Object> owned(long id, String user) {
    if (user == null || user.trim().isEmpty())
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
    Map<String, Object> e = mapper.findOwnedExperience(id, user);
    if (e == null)
      throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    return e;
  }
}
