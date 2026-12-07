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
  void sharkObservationDoesNotSpillIntoOtherFishStories() {
    String shark = question(request(items.getItem("EST-3"), 1)).getQuestionText();
    String angelfish = question(request(items.getItem("EST-1"), 1)).getQuestionText();
    assertThat(shark).contains("관찰");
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
    assertThat(question(request(items.getItem("EST-3"), 5)).getQuestionText()).contains("먼바다");
    assertThat(question(request(items.getItem("EST-11"), 5)).getQuestionText()).contains("영상");
  }

  private GeneratedQuestion question(QuestionGenerationRequest request) {
    GeneratedQuestion result = client.generateQuestion(request);
    GeneratedQuestion retry = client.generateQuestion(request);
    assertThat(result.getQuestionText())
        .as("%s day %d question %d", request.getProductId(), request.getDayNumber(), request.getQuestionNumber())
        .isNotBlank().doesNotContain("양말", request.getPetName()).isEqualTo(retry.getQuestionText());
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
