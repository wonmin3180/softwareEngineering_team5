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

/** Built-in artwork is keyed by catalog product, with a category fallback for new items. */
public final class AnimalPresentation {
  public static final String TIGER_SHARK = "FI-SW-02";
  private static final String[] SHARK_TITLES = { "관찰창 너머 첫 만남", "오늘은 관찰 시간에 늦는대", "오늘은 다른 길로 헤엄쳐", "봄 · 관찰실 대청소",
      "여름 · 화면에 햇빛이 비쳐", "가을 · 친구들이 보러 왔어", "겨울 · 관찰 화면이 꺼졌어" };

  private AnimalPresentation() {
  }

  public static String dayTitle(String productId, int day, String defaultTitle) {
    return TIGER_SHARK.equals(productId) ? SHARK_TITLES[day - 1] : defaultTitle;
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
