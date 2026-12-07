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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mybatis.jpetstore.dto.GeneratedQuestion;
import org.mybatis.jpetstore.dto.PreviousTurn;
import org.mybatis.jpetstore.dto.QuestionGenerationRequest;
import org.mybatis.jpetstore.service.CareMaterialCatalog;

class CareFocusTest {
  private final ObjectMapper mapper = new ObjectMapper();
  private final OpenAiResponsesTransport transport = mock(OpenAiResponsesTransport.class);

  private QuestionGenerationRequest request(int day, int number) {
    QuestionGenerationRequest input = new QuestionGenerationRequest();
    input.setExperienceId(99L);
    input.setPetName("모카");
    input.setProductId("FL-DLH-02");
    input.setAnimalName("Persian");
    input.setItemId("EST-16");
    input.setCategoryId("CATS");
    input.setTotalDays(7);
    input.setDayNumber(day);
    input.setQuestionNumber(number);
    input.setCareMaterials(new CareMaterialCatalog().forDay(input.getProductId(), input.getCategoryId(), day));
    return input;
  }

  private void add(QuestionGenerationRequest input, int day, int number, String question, String answer) {
    PreviousTurn t = new PreviousTurn();
    t.setDayNumber(day);
    t.setQuestionNumber(number);
    t.setQuestionText(question);
    t.setAnswerText(answer);
    input.getPreviousTurns().add(t);
  }

  private GeneratedQuestion generate(QuestionGenerationRequest input, String question) {
    Map<String, String> config = new HashMap<>();
    config.put("REPORT_OPENAI_ENABLED", "true");
    config.put("OPENAI_API_KEY", "offline-key");
    config.put("REPORT_OPENAI_MODEL", "offline-model");
    ObjectNode model = mapper.createObjectNode().put("questionText", question);
    if (input.getQuestionNumber() == 1) {
      model.put("answerType", "choice").putArray("options").add("하나").add("둘").add("셋");
    } else {
      model.put("answerType", "text").putArray("options");
    }
    when(transport.execute(any())).thenReturn(model);
    return new OpenAiQuestionClient(OpenAiReportConfig.fromEnvironment(config), transport).generateQuestion(input);
  }

  private JsonNode sentData() throws Exception {
    ArgumentCaptor<ObjectNode> sent = ArgumentCaptor.forClass(ObjectNode.class);
    verify(transport, times(1)).execute(sent.capture());
    return mapper.readTree(sent.getValue().at("/input/1/content").asText());
  }

  @Test
  void proposedGroomingIsNotAnInvitationToAskAboutBrushesTimesOrTechniques() {
    QuestionGenerationRequest input = request(2, 2);
    add(input, 2, 1, "늦게 들어오는 날 내 일과를 어떻게 조정할래?", "저녁에는 빗질해 줄게");
    for (String repeated : new String[] { "어떤 브러시를 쓸래?", "그럼 어떤 도구를 쓸래?", "몇 분씩 해 줄래?", "빗질을 한다면 어떻게 할래?",
        "내 털을 어느 방향으로 빗어 줄래?", "다음 손질은 언제 할래?", "빗질을 하려고 하는구나. 어떤 도구를 준비할래?", "내 털을 빗겨 준다면 몇 분씩 할래?" }) {
      assertThat(CareFocus.repeats(input, repeated)).as(repeated).isTrue();
    }
    assertThat(CareFocus.repeats(input, "빗질을 마치고 조용히 쉴 곳은 어디로 정할래?")).isFalse();
    assertThat(CareFocus.repeats(input, "빗질 소리에 내가 몸을 돌렸어. 혼자 쉴 때 어떤 신호를 보일까?")).isFalse();
  }

  @Test
  void neutralOpeningStillChecksForOneActionForcedByAllThreeOptions() {
    QuestionGenerationRequest input = request(3, 1);
    add(input, 2, 4, "어떤 일과를 챙길래?", "털을 빗어 줄게");
    GeneratedQuestion opening = new GeneratedQuestion();
    opening.setQuestionText("오늘은 어떻게 시작할까?");
    opening.setAnswerType("choice");
    opening.getOptions().add("저녁에 빗질할게");
    opening.getOptions().add("작은 브러시를 쓸게");
    opening.getOptions().add("천천히 빗어 줄게");
    assertThat(CareFocus.repeats(input, opening)).isTrue();
    opening.getOptions().set(2, "조용히 쉴 곳을 마련할게");
    assertThat(CareFocus.repeats(input, opening)).isFalse();
  }

  @Test
  void keepsTodaysPairsAndOnlyMarksTheMostRecentOne() throws Exception {
    QuestionGenerationRequest input = request(2, 3);
    add(input, 1, 4, "매일 어떤 장난감으로 놀아 줄래?", "어젯밤에는 공을 굴려 줄게");
    add(input, 2, 1, "집에 돌아오면 어느 일과부터 챙길래?", "털을 빗어 줄게");
    add(input, 2, 2, "쉬고 싶을 때는 어디로 갈 수 있을까?", "소파 옆에 담요를 깔아 둘게");
    String next = "소파 앞에는 가족이 자주 오가. 내가 편히 잘 수 있게 어느 길로 돌아갈래?";
    assertThat(generate(input, next).getQuestionText()).isEqualTo(next);
    JsonNode data = sentData();
    assertThat(data.path("previousTurns").size()).isEqualTo(2);
    assertThat(data.at("/previousTurns/0").has("immediate")).isFalse();
    assertThat(data.at("/previousTurns/1/immediate").asBoolean()).isTrue();
    assertThat(data.at("/previousTurns/1/answerText").asText()).isEqualTo("소파 옆에 담요를 깔아 둘게");
    assertThat(data.path("coveredActions").toString()).contains("빗질", "침구");
    assertThat(data.path("yesterdayActions").toString()).contains("놀이");
    assertThat(data.toString()).doesNotContain("어젯밤에는");
    assertThat(input.getPreviousTurns()).hasSize(3);
  }

  @Test
  void replacesOnlyRepeatedContentWithoutAnotherApiCall() throws Exception {
    QuestionGenerationRequest input = request(2, 2);
    add(input, 2, 1, "오늘 저녁은 어떻게 보낼까?", "털을 빗어 줄게");
    GeneratedQuestion result = generate(input, "내 털이 길어. 빗질은 몇 시에 할래?");
    assertThat(result.getQuestionText()).doesNotContain("빗질", "몇 시").contains("몸짓");
    assertThat(result.getAnswerType()).isEqualTo("text");
    assertThat(result.getOptions()).isEmpty();
    sentData();
  }

  @Test
  void newDayDoesNotReopenThePreviousGroomingRoutine() throws Exception {
    QuestionGenerationRequest input = request(3, 1);
    add(input, 2, 4, "내일을 위해 무엇을 정해 둘래?", "저녁 여덟 시에 빗질해 줄게");
    GeneratedQuestion result = generate(input, "오늘은 긴 털이 엉켜 있어. 빗질은 어떻게 할까?");
    assertThat(result.getQuestionText()).doesNotContain("빗질", "손질");
    assertThat(result.getAnswerType()).isEqualTo("choice");
    assertThat(result.getOptions()).hasSize(3).doesNotHaveDuplicates();
    JsonNode data = sentData();
    assertThat(data.path("previousTurns").size()).isZero();
    assertThat(data.path("yesterdayActions").toString()).contains("빗질");
    assertThat(data.toString()).doesNotContain("저녁 여덟 시");
  }

  @Test
  void noticesOtherActionsAndEarlierTurnsEvenWhenTheLastAnswerIsShort() {
    QuestionGenerationRequest input = request(1, 4);
    add(input, 1, 1, "처음으로 뭘 할까?", "사료를 챙겨 줄게");
    add(input, 1, 2, "그릇은 어떻게 할래?", "물그릇에 물도 채울게");
    add(input, 1, 3, "내가 쉬고 싶은지 어떻게 알 수 있을까?", "모르겠어");
    assertThat(CareFocus.repeats(input, "다음 사료는 언제 줄래?")).isTrue();
    assertThat(CareFocus.repeats(input, "내일은 몇 시에 물을 갈아 줄래?")).isTrue();
    assertThat(CareFocus.repeats(input, "내가 혼자 쉬고 싶을 땐 어디에 숨을 수 있을까?")).isFalse();
  }
}
