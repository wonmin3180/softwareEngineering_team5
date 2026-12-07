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

import org.mybatis.jpetstore.domain.Product;

/** Catalog text and artwork used in the experience views. */
public final class AnimalPresentation {
  public static final String TIGER_SHARK = "FI-SW-02";
  private static final String[] DAY_TITLES = { "오늘 처음 네 집에 왔어", "오늘은 집에 늦게 온대", "오늘은 내가 평소랑 좀 달라", "너와 맞이하는 따뜻한 봄",
      "햇살 가득한 여름날, 너와 나", "선선한 가을에도 네 곁에", "추운 겨울, 함께라서 따뜻해" };

  private static final String[] SNAKE_TITLES = { "처음 만난 관찰실", "오늘은 영상으로 만나는 날", "오늘은 바위 뒤에 있어", "봄 햇살이 비치는 바위",
      "한여름 해 질 무렵", "가을 바위틈의 풍경", "겨울 관찰 일지" };
  private static final String[] SHARK_TITLES = { "관찰창 너머 첫 만남", "오늘은 관찰 시간에 늦는대", "오늘은 다른 길로 헤엄쳐", "봄 · 관찰실 대청소",
      "여름 · 화면에 햇빛이 비쳐", "가을 · 친구들이 보러 왔어", "겨울 · 관찰 화면이 꺼졌어" };

  private AnimalPresentation() {
  }

  /** Translate the original caption only. A changed or unknown caption must not inherit an old translation. */
  public static String setupDescription(Product product) {
    String source = product == null ? null : product.getDescriptionText();
    if (source == null) {
      return null;
    }
    switch (source.trim()) {
      case "Salt Water fish from Australia":
        return "호주산 해수어";
      case "Fresh Water fish from Japan":
        return "일본산 민물고기";
      case "Fresh Water fish from China":
        return "중국산 민물고기";
      case "Friendly dog from England":
        return "잉글랜드 출신의 친근한 개";
      case "Cute dog from France":
        return "프랑스 출신의 귀여운 개";
      case "Great dog for a Fire Station":
        return "소방서에 잘 어울리는 개";
      case "Great family dog":
        return "가족과 함께 지내기 좋은 개";
      case "Great hunting dog":
        return "훌륭한 사냥개";
      case "Great companion dog":
        return "훌륭한 반려견";
      case "Doubles as a watch dog":
        return "경비견 역할도 해요";
      case "Friendly green friend":
        return "친근한 초록색 친구";
      case "Great for reducing mouse populations":
        return "쥐의 개체 수를 줄이는 데 탁월해요";
      case "Friendly house cat, doubles as a princess":
        return "공주 역할도 하는 친근한 집고양이";
      case "Great companion for up to 75 years":
        return "최대 75년까지 함께할 수 있는 훌륭한 친구";
      case "Great stress reliever":
        return "스트레스 해소에 탁월해요";
      default:
        return source;
    }
  }

  public static String dayTitle(String productId, int day) {
    if ("RP-SN-01".equals(productId))
      return SNAKE_TITLES[day - 1];
    return TIGER_SHARK.equals(productId) ? SHARK_TITLES[day - 1] : DAY_TITLES[day - 1];
  }

  public static String sprite(String productId, String categoryId) {
    if (TIGER_SHARK.equals(productId))
      return "tiger-shark";
    if ("FI-SW-01".equals(productId))
      return "angelfish";
    if ("FI-FW-01".equals(productId))
      return "koi";
    if ("RP-SN-01".equals(productId))
      return "snake";
    if ("FISH".equals(categoryId))
      return "goldfish";
    if ("CATS".equals(categoryId))
      return "ginger-cat";
    if ("DOGS".equals(categoryId))
      return "retriever";
    if ("BIRDS".equals(categoryId))
      return "parrot";
    if ("REPTILES".equals(categoryId))
      return "iguana";
    return "paw";
  }
}
