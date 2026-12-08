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

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mybatis.jpetstore.domain.Item;
import org.mybatis.jpetstore.domain.Product;
import org.mybatis.jpetstore.dto.GeneratedQuestion;
import org.mybatis.jpetstore.dto.PreviousTurn;
import org.mybatis.jpetstore.dto.QuestionGenerationRequest;
import org.mybatis.jpetstore.mapper.ItemMapper;
import org.mybatis.jpetstore.mapper.MapperTestContext;
import org.mybatis.jpetstore.service.CareMaterialCatalog;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = MapperTestContext.class)
class StubAiClientTest {
  private final StubAiClient client = new StubAiClient();
  private final CareMaterialCatalog catalog = new CareMaterialCatalog();

  @Autowired
  private ItemMapper items;

  @Test
  void bothSpecialAnimalsKeepHomeContextAndBranchingForSevenDays() {
    for (String id : new String[] { "EST-3", "EST-11", "EST-12" }) {
      for (int day = 1; day <= 7; day++) {
        QuestionGenerationRequest input = request(items.getItem(id), day);
        assertThat(question(input).getQuestionText()).contains("가상").doesNotContain("관찰센터", "야생동물센터", "영상실", "해설사");
        checkDay(input);
      }
    }
  }

  @Test
  void everyCatalogAnimalHasSevenReplayableDaysWithThreeDistinctBranches() {
    Map<String, Item> animals = new HashMap<>();
    for (Item item : items.getAllItemList()) {
      animals.putIfAbsent(item.getProduct().getProductId(), item);
    }
    assertThat(animals).hasSize(16);
    for (Item animal : animals.values()) {
      for (int day = 1; day <= 7; day++) {
        checkDay(request(animal, day));
      }
    }
  }

  private void checkDay(QuestionGenerationRequest request) {
    GeneratedQuestion first = question(request);
    assertThat(first.getOptions()).hasSize(3).doesNotHaveDuplicates();
    Set<String> replies = new HashSet<>();
    for (String option : first.getOptions()) {
      assertThat(option).isNotBlank().doesNotContain("양말", request.getPetName());
      request.getPreviousTurns().clear();
      request.setQuestionNumber(1);
      answer(request, first, option);
      GeneratedQuestion second = question(request);
      replies.add(second.getQuestionText());
      answer(request, second, "조금 떨어져서 기다릴게");
      answer(request, question(request), "오늘 본 모습을 기록할게");
      question(request);
    }
    assertThat(replies).as("%s day %d", request.getProductId(), request.getDayNumber()).hasSize(3);
  }

  @Test
  void sharkHomeSimulationDoesNotSpillIntoOtherFishStories() {
    String shark = question(request(items.getItem("EST-3"), 1)).getQuestionText();
    String angelfish = question(request(items.getItem("EST-1"), 1)).getQuestionText();
    assertThat(shark).contains("가상의 집").doesNotContain("관찰센터");
    assertThat(angelfish).doesNotContain("관찰센터", "관찰창").isNotEqualTo(shark);
  }

  @Test
  void separateDogExperiencesRotateTheOpeningScene() {
    QuestionGenerationRequest request = request(items.getItem("EST-6"), 1);
    Set<String> openings = new HashSet<>();
    Set<String> choices = new HashSet<>();
    for (long id = 42; id < 45; id++) {
      request.setExperienceId(id);
      GeneratedQuestion first = question(request);
      openings.add(first.getQuestionText());
      choices.add(first.getOptions().toString());
      checkDay(request);
      request.getPreviousTurns().clear();
      request.setQuestionNumber(1);
    }
    assertThat(openings).hasSize(3);
    assertThat(choices).hasSize(3);
  }

  @Test
  void usesBreedTraitsAndDifferentSummerActivities() {
    assertThat(question(request(items.getItem("EST-6"), 3)).getQuestionText()).contains("주름");
    assertThat(question(request(items.getItem("EST-16"), 3)).getQuestionText()).contains("털");
    assertThat(question(request(items.getItem("EST-18"), 3)).getQuestionText()).contains("콧노래");
    assertThat(question(request(items.getItem("EST-6"), 5)).getQuestionText()).contains("산책");
    assertThat(question(request(items.getItem("EST-20"), 5)).getQuestionText()).contains("수조");
    assertThat(question(request(items.getItem("EST-4"), 5)).getQuestionText()).contains("연못");
    assertThat(question(request(items.getItem("EST-3"), 5)).getQuestionText()).contains("해수 공간");
    assertThat(question(request(items.getItem("EST-11"), 5)).getQuestionText()).contains("가상 생활 공간");
  }

  @Test
  void theNextDecisionFollowsTheAnswerAndNotJustTheDay() {
    QuestionGenerationRequest dog = request(items.getItem("EST-6"), 2);
    GeneratedQuestion first = question(dog);
    answer(dog, first, first.getOptions().get(1));
    GeneratedQuestion second = question(dog);
    assertThat(second.getQuestionText()).contains("걷는 길").doesNotContain("뭘 먼저 하고 갈래");
    answer(dog, second, "엄마가 대신 산책할게");
    GeneratedQuestion third = question(dog);
    assertThat(third.getQuestionText()).contains("엄마", "산책").doesNotContain("엄마가 대신 산책할게");
    dog.getPreviousTurns().get(1).setAnswerText("아침 7시쯤 챙길게");
    assertThat(question(dog).getQuestionText()).contains("아침 7시").doesNotContain("엄마");
    dog.getPreviousTurns().get(1).setAnswerText("엄마에게 부탁하지 않을게");
    String declined = question(dog).getQuestionText();
    assertThat(declined).doesNotContain("엄마", "부탁한다면").contains("산책");
    dog.getPreviousTurns().get(1).setAnswerText("잘 모르겠어");
    assertThat(question(dog).getQuestionText()).isEqualTo(declined);
    answer(dog, question(dog), "저녁 7시에 문자로 연락할게");
    assertThat(question(dog).getQuestionText()).contains("저녁 7시", "연락").doesNotContain("약속");
  }

  @Test
  void firstDayUsesTheChosenObjectWithoutTurningTheOwnersRoomIntoTheAnimalsRoom() {
    QuestionGenerationRequest cat = request(items.getItem("EST-16"), 1);
    GeneratedQuestion first = question(cat);
    answer(cat, first, first.getOptions().get(0));
    answer(cat, question(cat), "방해되지 않게 거실에 담요를 깔아 줄게");
    GeneratedQuestion third = question(cat);
    assertThat(third.getQuestionText()).contains("담요");
    answer(cat, third, "내 방에 물그릇을 둘게");
    assertThat(question(cat).getQuestionText()).contains("네 방", "물그릇").doesNotContain("내 방");
  }

  @Test
  void groomingIsOneDecisionNotAWholeDayOfToolsAndTiming() {
    for (String item : new String[] { "EST-8", "EST-16" }) {
      QuestionGenerationRequest request = request(items.getItem(item), 3);
      GeneratedQuestion first = question(request);
      assertThat(first.getQuestionText()).contains("털");
      for (String option : first.getOptions()) {
        request.getPreviousTurns().clear();
        request.setQuestionNumber(1);
        answer(request, first, option);
        for (int number = 2; number <= 4; number++) {
          GeneratedQuestion followUp = question(request);
          assertThat(followUp.getQuestionText()).doesNotContain("빗질", "손질", "빗을", "빗어", "브러시");
          answer(request, followUp, "매일 저녁에 브러시로 빗어 줄게");
        }
      }
    }
  }

  @Test
  void groomingFromALiveOrOlderChoiceLeadsToRestThenANewDay() {
    for (String item : new String[] { "EST-8", "EST-16" }) {
      QuestionGenerationRequest request = request(items.getItem(item), 2);
      GeneratedQuestion first = question(request);
      assertThat(first.getQuestionText()).doesNotContain("빗질", "빗어");
      first.setQuestionText("오늘은 네가 늦는대. 내 저녁 일과는 어떻게 챙길래?");
      answer(request, first, "빗질해 줄게");
      GeneratedQuestion second = question(request);
      assertThat(second.getQuestionText()).contains("몸짓").doesNotContain("빗질");
      answer(request, second, "털을 빗어 줄게");
      GeneratedQuestion third = question(request);
      assertThat(third.getQuestionText()).contains("잠들어").doesNotContain("빗질");
      answer(request, third, "브러시로 손질할게");
      GeneratedQuestion fourth = question(request);
      assertThat(fourth.getQuestionText()).contains("움직이는 모습").doesNotContain("빗질");
      answer(request, fourth, "평소처럼 걷는지 볼게");
      request.setDayNumber(3);
      request.setQuestionNumber(1);
      request.setCareMaterials(catalog.forDay(request.getProductId(), request.getCategoryId(), 3));
      GeneratedQuestion nextDay = question(request);
      assertThat(nextDay.getQuestionText()).contains(item.equals("EST-8") ? "문턱" : "식탁").doesNotContain("빗질", "손질");
      answer(request, nextDay, nextDay.getOptions().get(0));
      assertThat(question(request).getQuestionText()).contains(item.equals("EST-8") ? "가방" : "청소기");
    }
  }

  @Test
  void groomingDoesNotReplaceResidentPetOrSeasonalDecisions() {
    QuestionGenerationRequest firstDay = request(items.getItem("EST-16"), 1);
    firstDay.setHasExistingPet(true);
    firstDay.setExistingPetType("강아지");
    answer(firstDay, question(firstDay), "빗질해 줄게");
    answer(firstDay, question(firstDay), "빗질해 줄게");
    assertThat(question(firstDay).getQuestionText()).contains("강아지").doesNotContain("빗질");
    QuestionGenerationRequest summer = request(items.getItem("EST-16"), 5);
    GeneratedQuestion first = question(summer);
    answer(summer, first, first.getOptions().get(0));
    answer(summer, question(summer), "빗질해 줄게");
    assertThat(question(summer).getQuestionText()).contains("그늘").doesNotContain("빗질");
  }

  @Test
  void legacyChoicesDoNotRepeatTheThirdQuestionAfterAnUnclearReply() {
    QuestionGenerationRequest request = request(items.getItem("EST-6"), 2);
    answer(request, question(request), "나가기 전에 저녁에 할 일을 나눠 둘게");
    GeneratedQuestion second = question(request);
    answer(request, second, "모르겠어");
    assertThat(question(request).getQuestionText()).isNotEqualTo(second.getQuestionText());
  }

  private GeneratedQuestion question(QuestionGenerationRequest request) {
    GeneratedQuestion result = client.generateQuestion(request);
    GeneratedQuestion retry = client.generateQuestion(request);
    assertThat(result.getQuestionText())
        .as("%s day %d question %d", request.getProductId(), request.getDayNumber(), request.getQuestionNumber())
        .isNotBlank().doesNotContain("양말", "지금 나랑 뭘 먼저 하고 갈래", "내 모습에서 뭘 더 보고 싶어", request.getPetName())
        .isEqualTo(retry.getQuestionText());
    assertThat(CareFocus.repeats(request, result.getQuestionText()))
        .as("%s day %d question %d repeats an earlier action: %s", request.getProductId(), request.getDayNumber(),
            request.getQuestionNumber(), result.getQuestionText())
        .isFalse();
    assertThat(result.getAnswerType()).isEqualTo(request.getQuestionNumber() == 1 ? "choice" : "text");
    assertThat(retry.getAnswerType()).isEqualTo(result.getAnswerType());
    assertThat(retry.getOptions()).isEqualTo(result.getOptions());
    if (request.getQuestionNumber() > 1) {
      assertThat(result.getOptions()).isEmpty();
    }
    return result;
  }

  private void answer(QuestionGenerationRequest request, GeneratedQuestion question, String text) {
    PreviousTurn turn = new PreviousTurn();
    turn.setDayNumber(request.getDayNumber());
    turn.setQuestionNumber(request.getQuestionNumber());
    turn.setQuestionText(question.getQuestionText());
    turn.setAnswerType(question.getAnswerType());
    turn.setAnswerText(text);
    request.getPreviousTurns().add(turn);
    request.setQuestionNumber(request.getQuestionNumber() + 1);
  }

  private QuestionGenerationRequest request(Item item, int day) {
    Product product = item.getProduct();
    QuestionGenerationRequest request = new QuestionGenerationRequest();
    request.setExperienceId(42L);
    request.setItemId(item.getItemId());
    request.setProductId(product.getProductId());
    request.setCategoryId(product.getCategoryId());
    request.setAnimalName(product.getName());
    request.setPetName("몽글콩");
    request.setTotalDays(7);
    request.setDayNumber(day);
    request.setQuestionNumber(1);
    request.setMonthlyBudget(100000);
    request.setAbsenceRange("8");
    request.setHasExistingPet(false);
    request.setCareMaterials(catalog.forDay(product.getProductId(), product.getCategoryId(), day));
    return request;
  }
}
