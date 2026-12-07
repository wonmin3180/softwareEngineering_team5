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
package org.mybatis.jpetstore.web.preview;

import java.io.Serializable;
import java.util.Objects;

import org.mybatis.jpetstore.web.AnimalPresentation;

/** Mock animal profile derived from one of the JPetStore sample catalog item IDs. */
public final class PreviewAnimal implements Serializable {
  private static final long serialVersionUID = 1L;

  private final String itemId;
  private final String productId;
  private final String categoryId;
  private final String label;
  private final String petName;
  private final String description;
  private final String action;

  private PreviewAnimal(String itemId, String productId, String categoryId, String label, String petName,
      String description, String action) {
    this.itemId = itemId;
    this.productId = productId;
    this.categoryId = categoryId;
    this.label = label;
    this.petName = petName;
    this.description = description;
    this.action = action;
  }

  public String getItemId() {
    return itemId;
  }

  public String getProductId() {
    return productId;
  }

  public String getCategoryId() {
    return categoryId;
  }

  public String getLabel() {
    return label;
  }

  public String getPetName() {
    return petName;
  }

  public String getSprite() {
    return AnimalPresentation.sprite(productId, categoryId);
  }

  public String getDescription() {
    return description;
  }

  boolean isCompanion() {
    return "CATS".equals(categoryId) || "DOGS".equals(categoryId);
  }

  /** Seed inventory for the sample catalog used by this isolated preview. */
  public int getStock() {
    return "EST-19".equals(itemId) ? 0 : 10000;
  }

  public boolean isSeasonalCareAvailable() {
    return "CATS".equals(categoryId) || "DOGS".equals(categoryId) || "BIRDS".equals(categoryId);
  }

  String action(int day, int answered) {
    if (AnimalPresentation.TIGER_SHARK.equals(productId))
      return "SWIM";
    if (day == 2 && answered < 2)
      return "FEED";
    if (day == 1 || day == 4 || day == 6)
      return action;
    return "IDLE";
  }

  static PreviewAnimal[] catalogItems() {
    PreviewAnimal[] items = new PreviewAnimal[28];
    for (int item = 1; item <= items.length; item++) {
      items[item - 1] = find("EST-" + item);
    }
    return items;
  }

  static PreviewAnimal find(String itemId) {
    if (itemId == null || !itemId.matches("EST-(?:[1-9]|1[0-9]|2[0-8])"))
      return null;
    int item = Integer.parseInt(itemId.substring(4));
    if (item <= 2)
      return new PreviewAnimal(itemId, "FI-SW-01", "FISH", "해수 엔젤피시", "하늘", "푸른 물속을 헤엄치는 해수 엔젤피시", "SWIM");
    if (item == 3)
      return new PreviewAnimal(itemId, AnimalPresentation.TIGER_SHARK, "FISH", "타이거샤크", "파도", "해양 관찰센터에서 만나는 타이거샤크",
          "SWIM");
    if (item <= 5)
      return new PreviewAnimal(itemId, "FI-FW-01", "FISH", "비단잉어", "단이", "알록달록한 무늬의 비단잉어", "SWIM");
    if (item == 20 || item == 21)
      return new PreviewAnimal(itemId, "FI-FW-02", "FISH", "금붕어", "금이", "수조 환경과 수질 관리가 필요한 담수어", "SWIM");
    if (item == 11 || item == 12)
      return new PreviewAnimal(itemId, "RP-SN-01", "REPTILES", "뱀", "단추",
          "※ JPetStore 예시 상품 정보이며 실제 사육 적합성은 별도 확인이 필요합니다.", "IDLE");
    if (item == 13)
      return new PreviewAnimal(itemId, "RP-LI-02", "REPTILES", "이구아나", "잎새", "온도와 조명 등 사육 환경을 세심히 관리해야 하는 파충류", "IDLE");
    if (item == 14 || item == 15)
      return new PreviewAnimal(itemId, "FL-DSH-01", "CATS", "맨스", "두부", "꼬리가 짧거나 없는 특징을 가진 고양이", "LOOK");
    if (item == 16 || item == 17)
      return new PreviewAnimal(itemId, "FL-DLH-02", "CATS", "페르시안", "두부", "차분한 실내 생활을 하는 장모종 고양이", "LOOK");
    if (item == 18 || item == 19)
      return new PreviewAnimal(itemId, item == 18 ? "AV-CB-01" : "AV-SB-02", "BIRDS", item == 18 ? "아마존앵무" : "핀치",
          "초록이", "사회적 교감과 안전한 활동 공간이 필요한 새", "HOP");

    String productId;
    String label;
    if (item <= 7) {
      productId = "K9-BD-01";
      label = "비글";
    } else if (item == 8) {
      productId = "K9-PO-02";
      label = "푸들";
    } else if (item <= 10) {
      productId = "K9-DL-01";
      label = "달마시안";
    } else if (item <= 25) {
      productId = "K9-RT-02";
      label = "래브라도 리트리버";
    } else if (item <= 27) {
      productId = "K9-CW-01";
      label = "치와와";
    } else {
      productId = "K9-RT-01";
      label = "골든 리트리버";
    }
    return new PreviewAnimal(itemId, productId, "DOGS", label, "보리", "활동량이 많고 사람과 함께하는 것을 좋아하는 개", "WALK");
  }

  @Override
  public boolean equals(Object other) {
    if (this == other)
      return true;
    if (!(other instanceof PreviewAnimal))
      return false;
    return itemId.equals(((PreviewAnimal) other).itemId);
  }

  @Override
  public int hashCode() {
    return Objects.hash(itemId);
  }
}
