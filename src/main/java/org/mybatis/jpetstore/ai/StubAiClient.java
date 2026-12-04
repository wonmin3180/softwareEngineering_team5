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

import java.util.Arrays;

import org.mybatis.jpetstore.dto.GeneratedQuestion;
import org.mybatis.jpetstore.dto.QuestionGenerationRequest;

public class StubAiClient implements AiClient {

  @Override
  public GeneratedQuestion generateQuestion(QuestionGenerationRequest request) {
    GeneratedQuestion question = new GeneratedQuestion();

    switch (request.getQuestionNumber()) {
      case 1:
        question.setQuestionText("나는 " + request.getPetName() + "! 오늘 내가 편하게 지낼 수 있도록 무엇부터 해줄 거야?");
        question.setAnswerType("choice");
        question.setOptions(Arrays.asList("조용히 쉴 공간을 준비한다", "필요한 돌봄 정보를 먼저 확인한다", "아직 정하지 않았다"));
        break;

      case 2:
        question.setQuestionText("그 방법을 실제로 해주려면 어떤 준비가 필요할까?");
        question.setAnswerType("text");
        break;

      case 3:
        question.setQuestionText("준비한 방법을 바로 쓰기 어려워지면 어떻게 해줄 거야?");
        question.setAnswerType("text");
        break;

      case 4:
        question.setQuestionText("오늘 생각한 방법을 실행하려면 내가 오기 전에 무엇을 하나 확인해둘 거야?");
        question.setAnswerType("text");
        break;

      default:
        throw new IllegalArgumentException("문항 번호는 1~4여야 합니다.");
    }

    return question;
  }
}