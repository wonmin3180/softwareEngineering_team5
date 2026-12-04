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
import java.util.List;
import java.util.Set;

import org.mybatis.jpetstore.dto.GeneratedQuestion;

public class AiQuestionValidator {

  public void validate(GeneratedQuestion question) {
    if (question == null) {
      throw new IllegalStateException("생성된 질문이 없습니다.");
    }

    if (isBlank(question.getQuestionText())) {
      throw new IllegalStateException("질문 문구가 비어 있습니다.");
    }

    String answerType = question.getAnswerType();

    if (!"choice".equals(answerType) && !"text".equals(answerType)) {
      throw new IllegalStateException("지원하지 않는 답변 유형입니다.");
    }

    List<String> options = question.getOptions();

    if (options == null) {
      throw new IllegalStateException("선택지 목록이 없습니다.");
    }

    if ("text".equals(answerType)) {
      if (!options.isEmpty()) {
        throw new IllegalStateException("자유 입력형에는 선택지가 없어야 합니다.");
      }
      return;
    }

    if (options.isEmpty()) {
      throw new IllegalStateException("선택형에는 선택지가 필요합니다.");
    }

    Set<String> uniqueOptions = new HashSet<>();

    for (String option : options) {
      if (isBlank(option)) {
        throw new IllegalStateException("빈 선택지는 사용할 수 없습니다.");
      }

      if (!uniqueOptions.add(option.trim())) {
        throw new IllegalStateException("중복된 선택지는 사용할 수 없습니다.");
      }
    }
  }

  private boolean isBlank(String value) {
    return value == null || value.trim().isEmpty();
  }
}