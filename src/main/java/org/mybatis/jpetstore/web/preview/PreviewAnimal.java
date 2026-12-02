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

/** Sample catalog items. Live item and profile lookups are supplied by the team controllers. */
public enum PreviewAnimal {
  CAT("EST-16", "FL-DLH-02", "CATS", "페르시안", "두부", "ginger-cat"),
  DOG("EST-22", "K9-RT-02", "DOGS", "래브라도 리트리버", "보리", "retriever"),
  FISH("EST-20", "FI-FW-02", "FISH", "금붕어", "금이", "goldfish"),
  BIRD("EST-18", "AV-CB-01", "BIRDS", "아마존앵무", "초록이", "parrot"),
  LIZARD("EST-13", "RP-LI-02", "REPTILES", "이구아나", "잎새", "iguana"),
  SNAKE("EST-11", "RP-SN-01", "REPTILES", "방울뱀", "단추", "snake");

  private final String itemId;
  private final String productId;
  private final String categoryId;
  private final String label;
  private final String petName;
  private final String sprite;

  PreviewAnimal(String itemId, String productId, String categoryId, String label, String petName, String sprite) {
    this.itemId = itemId;
    this.productId = productId;
    this.categoryId = categoryId;
    this.label = label;
    this.petName = petName;
    this.sprite = sprite;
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
    return sprite;
  }

  static PreviewAnimal find(String itemId) {
    if (itemId == null)
      return CAT;
    for (PreviewAnimal animal : values()) {
      if (animal.itemId.equals(itemId))
        return animal;
    }
    return null;
  }

  String action(int day, int answered) {
    if (day == 2 && answered < 2)
      return "FEED";
    if (day == 1 || day == 4 || day == 6) {
      switch (this) {
        case DOG:
          return "WALK";
        case FISH:
          return "SWIM";
        case BIRD:
          return "HOP";
        case CAT:
          return "LOOK";
        default:
          return "IDLE";
      }
    }
    return "IDLE";
  }
}
