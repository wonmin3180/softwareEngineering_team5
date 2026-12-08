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
package org.mybatis.jpetstore.support;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PetNameTextTest {
  @Test
  void theAnimalSpeaksAndTheUserRepliesWithoutChangingReportNames() {
    PetNameText pet = new PetNameText("구름", "CATS", false);
    assertEquals("내가 다가가면 나를 어디서 기다릴래?", pet.question("[[PET_NAME]]이 다가가면 [[PET_NAME]]을 어디서 기다릴래?"));
    assertEquals("네가 오면 네 옆에 앉을게", pet.choice("[[PET_NAME]]가 오면 [[PET_NAME]]의 옆에 앉을게"));
    assertEquals("나와 함께 쉴래?", pet.question("고양이와 함께 쉴래?"));
    assertEquals("나와 함께 쉴래?", pet.question("구름과 함께 쉴래?"));
    assertEquals("구름과 함께 지냈어요.", pet.render("[[PET_NAME]]와 함께 지냈어요."));
  }

  @Test
  void oldIntroductionsAreRemovedWithoutRewritingOrdinaryWordsQuotesOrHousemates() {
    PetNameText pet = new PetNameText("봄", "CATS", true);
    assertEquals("봄이 왔어. 내 옆에 앉을래?", pet.question("안녕, 나는 봄! 봄이 왔어. 내 옆에 앉을래?"));
    assertEquals("고양이와 함께 ‘봄아!’ 하고 불렀어.", pet.question("고양이와 함께 ‘봄아!’ 하고 불렀어."));
    PetNameText shark = new PetNameText("파도", "FISH", false);
    assertEquals("나는 타이거샤크야! 무슨 색이 보여?", shark.question("안녕, 나는 타이거샤크 파도! 무슨 색이 보여?"));
  }
}
