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

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Fixed scenarios for the preview until the question service is connected. */
enum PlayDay {
  ARRIVAL("오늘 처음 네 집에 왔어", "이동장 문이 열렸네. 나, 어디부터 둘러보면 좋을까?", "숨을 곳을 마련한 조용한 방|내가 곁에 있는 거실 한쪽|이동장을 둔 자리",
      "거기서 조금 더 편안해지도록 뭘 해줄래?", "문밖에서 소리가 나서 다시 웅크렸어. 이럴 땐 어떻게 해줄래?", "조금 떨어져서 기다릴게|내가 쓰는 공간을 잠시 비워줄게|숨을 자리를 하나 더 마련할게",
      "내 첫날을 위해 입양 전에 무엇을 준비해 둘래?"),
  AWAY("오늘은 집에 늦게 온대", "오늘은 네가 평소보다 늦게 온대. 내 저녁 돌봄은 어떻게 챙겨줄래?", "평소 일정을 먼저 확인할게|가족에게 돌봄을 부탁할게|출발 전 필요한 물품을 챙길게",
      "그 방법을 오늘 어떻게 실행할 거야?", "귀가가 예상보다 한 시간 더 늦어졌대. 어떤 계획을 먼저 조정할래?", "돌봐 줄 사람에게 연락할게|돌봄 일정을 다시 확인할게|준비한 대안을 확인할게",
      "다음 외출 전에 미리 정해둘 일 하나는 뭐야?"),
  CHANGE("오늘은 내가 평소랑 좀 달라", "오늘은 평소에 좋아하던 창가에 잘 안 가게 돼. 무엇부터 살펴볼래?", "방 안에서 달라진 점|내 평소 행동 기록|언제부터 달라졌는지",
      "무엇을 보고 어떻게 기록해 둘래?", "저녁이 돼도 창가를 지나쳐. 이제 어떻게 할래?", "관찰한 내용을 정리할게|생활 공간을 다시 살펴볼게|상담할 곳을 확인할게",
      "그때 쓸 수 있게 미리 알아둘 것은 뭐야?"),
  SPRING("봄 · 내 자리에 상자가 쌓였어", "봄맞이 정리를 하다가 내 자리에 상자가 놓였어. 어디부터 정리할래?", "내가 다니는 길|내가 쉬는 자리|정리할 물건의 위치", "그곳에서 무엇부터 옮길래?",
      "정리가 저녁까지 길어진대. 내 자리는 어떻게 해줄래?", "쉴 자리를 먼저 비울게|정리 시간을 나눌게|다른 방에 공간을 마련할게", "다음 정리 전에 무엇을 정해둘래?"),
  SUMMER("여름 · 창가가 달라졌어", "오후가 되니 내가 쉬던 창가에 햇빛이 오래 들어와. 어디부터 살펴볼래?", "그늘진 자리|창가를 쓰는 시간|방 안의 다른 공간",
      "내가 그곳을 쓸 수 있게 어떻게 바꿔줄래?", "옮겨 둔 자리에도 햇빛이 들어오기 시작했어. 어떻게 할래?", "다른 자리를 살펴볼게|시간대별로 햇빛을 확인할게|그늘을 마련할게",
      "내일을 위해 미리 확인할 것은 뭐야?"),
  AUTUMN("가을 · 손님이 집에 온대", "오늘은 손님이 오는데 내가 쉬는 곳 앞으로 지나간대. 무엇부터 바꿀래?", "손님이 다니는 길|내가 쉴 방|방문 시간", "손님이 오기 전에 어떻게 준비해 둘래?",
      "손님이 예정보다 일찍 도착했어. 어떤 걸 먼저 할래?", "조용한 자리를 열어줄게|손님에게 먼저 알려줄게|준비 순서를 바꿀게", "손님과 미리 정해둘 약속은 뭐야?"),
  WINTER("겨울 · 돌봄 도구를 쓸 수 없어", "겨울 저녁인데 평소 쓰던 급수기를 잠시 쓸 수 없대. 무엇부터 확인할래?", "대신 쓸 물그릇|내가 물을 마시는 자리|급수기를 다시 쓸 수 있는 시간",
      "그동안 내가 물을 마실 자리를 어떻게 준비할래?", "내일까지도 급수기를 쓰기 어렵대. 어떻게 대응할래?", "물그릇을 다시 점검할게|돌봄 일정을 조정할게|교체할 도구를 확인할게",
      "같은 일이 생기면 바로 쓸 수 있게 무엇을 마련할래?");

  final String title;
  private final String[] prompts;
  private final List<String> firstOptions;
  private final List<String> thirdOptions;

  PlayDay(String title, String first, String firstChoices, String second, String third, String thirdChoices,
      String fourth) {
    this.title = title;
    this.prompts = new String[] { first, second, third, fourth };
    this.firstOptions = Arrays.asList(firstChoices.split("[|]"));
    this.thirdOptions = Arrays.asList(thirdChoices.split("[|]"));
  }

  List<String> options(int index, boolean firstText, PreviewAnimal animal) {
    if (index == 0 && !firstText) {
      if (this == ARRIVAL && animal != PreviewAnimal.CAT && animal != PreviewAnimal.DOG) {
        return Arrays.asList("주변에서 달라진 점을 살펴볼게", "조용히 관찰할게", "생활 공간을 확인할게");
      }
      if (this == WINTER && animal != PreviewAnimal.CAT && animal != PreviewAnimal.DOG) {
        return Arrays.asList("대체 도구", "사용 중인 생활 공간", "다시 사용할 수 있는 시간");
      }
      return firstOptions;
    }
    if (index == 2 && this == WINTER && animal != PreviewAnimal.CAT && animal != PreviewAnimal.DOG) {
      return Arrays.asList("대체 도구를 살펴볼게", "돌봄 시간을 확인할게", "필요한 물품을 준비할게");
    }
    return index == 2 ? thirdOptions : Collections.emptyList();
  }

  String prompt(int index, boolean firstText, List<String> answers, PreviewAnimal animal) {
    boolean companion = animal == PreviewAnimal.CAT || animal == PreviewAnimal.DOG;
    if (this == ARRIVAL && !companion) {
      if (index == 0)
        return "새로운 내 생활 공간이 아직 낯설어. 무엇부터 살펴봐 줄래?";
      if (index == 2)
        return "주변이 갑자기 소란해졌어. 내가 적응하도록 어떻게 도와줄래?";
    }
    if (this == CHANGE && !companion && index == 0)
      return "오늘은 평소 자주 머물던 자리에 가지 않았어. 무엇부터 살펴볼래?";
    if (this == WINTER && !companion && index == 0)
      return "겨울 저녁에 평소 쓰는 돌봄 도구를 쓸 수 없대. 무엇부터 확인할래?";
    if (this == WINTER && !companion && index == 1)
      return "그 도구를 다시 쓸 때까지 어떻게 준비해 둘래?";
    if (this == WINTER && !companion && index == 2)
      return "내일까지도 도구를 쓰기 어렵대. 무엇을 먼저 조정할래?";
    if (firstText) {
      return "아직 이동장 밖이 조금 낯설어. 내가 처음 쉴 자리를 어떻게 꾸며줄래?";
    }
    if (index > 0) {
      String previous = answers.get(index - 1);
      if (previous.length() <= 60) {
        return "‘" + previous + "’라고 했지? " + prompts[index];
      }
    }
    return prompts[index];
  }
}
