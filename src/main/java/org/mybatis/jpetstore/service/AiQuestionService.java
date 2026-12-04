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

import org.mybatis.jpetstore.ai.AiClient;
import org.mybatis.jpetstore.dto.GeneratedQuestion;
import org.mybatis.jpetstore.dto.QuestionGenerationRequest;
import org.mybatis.jpetstore.validator.AiQuestionValidator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class AiQuestionService {

  private final AiClient aiClient;
  private final AiQuestionValidator questionValidator = new AiQuestionValidator();

  @Autowired
  public AiQuestionService(AiClient aiClient) {
    this.aiClient = aiClient;
  }

  public GeneratedQuestion generateQuestion(QuestionGenerationRequest request) {
    validateRequest(request);

    GeneratedQuestion question = aiClient.generateQuestion(request);
    questionValidator.validate(question);

    return question;
  }

  private void validateRequest(QuestionGenerationRequest request) {
    if (request == null) {
      throw new IllegalArgumentException("질문 생성 요청이 필요합니다.");
    }

    if (request.getExperienceId() == null) {
      throw new IllegalArgumentException("체험 ID가 필요합니다.");
    }

    if (request.getItemId() == null || request.getItemId().trim().isEmpty()) {
      throw new IllegalArgumentException("상품 항목 ID가 필요합니다.");
    }

    if (request.getTotalDays() != 3 && request.getTotalDays() != 7) {
      throw new IllegalArgumentException("체험 기간은 3일 또는 7일이어야 합니다.");
    }

    if (request.getDayNumber() < 1 || request.getDayNumber() > request.getTotalDays()) {
      throw new IllegalArgumentException("체험 일차가 올바르지 않습니다.");
    }

    if (request.getQuestionNumber() < 1 || request.getQuestionNumber() > 4) {
      throw new IllegalArgumentException("문항 번호는 1~4여야 합니다.");
    }

    if (request.getPetName() == null || request.getPetName().trim().isEmpty()) {
      throw new IllegalArgumentException("체험 동물 이름이 필요합니다.");
    }
  }
}
