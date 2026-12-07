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
package org.mybatis.jpetstore.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mybatis.jpetstore.domain.Item;
import org.mybatis.jpetstore.domain.Product;
import org.mybatis.jpetstore.mapper.ItemMapper;
import org.mybatis.jpetstore.mapper.MapperTestContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = MapperTestContext.class)
class AnimalPresentationTest {
  @Autowired
  private ItemMapper mapper;

  @Test
  void translatesAllSeedItemsWithoutChangingTheCatalog() {
    List<Item> items = mapper.getAllItemList();

    assertThat(items).hasSize(28);
    for (Item item : items) {
      Product product = item.getProduct();
      String original = product.getDescription();
      String translation = AnimalPresentation.setupDescription(product);
      assertThat(translation).as(item.getItemId()).containsPattern("[가-힣]").doesNotContain("<", ">");
      assertThat(product.getDescription()).isEqualTo(original);
    }
  }

  @Test
  void identicalCaptionsGetTheSameTranslationEvenForTheShark() {
    for (String id : new String[] { "EST-1", "EST-2", "EST-3" }) {
      Product product = mapper.getItem(id).getProduct();
      assertThat(product.getDescriptionText()).isEqualTo("Salt Water fish from Australia");
      assertThat(AnimalPresentation.setupDescription(product)).isEqualTo("호주산 해수어");
    }
  }

  @Test
  void usesTheActualTextInsteadOfGuessingFromTheProductId() {
    Product product = new Product();
    product.setProductId(AnimalPresentation.TIGER_SHARK);
    assertThat(AnimalPresentation.setupDescription(product)).isNull();
    product.setDescription("<img src='dog.gif'> Friendly dog from England");
    assertThat(AnimalPresentation.setupDescription(product)).isEqualTo("잉글랜드 출신의 친근한 개");
    product.setDescription("<img src='other.gif'> 변경된 상품 소개");
    assertThat(AnimalPresentation.setupDescription(product)).isEqualTo("변경된 상품 소개");
  }
}
