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

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.mybatis.jpetstore.ai.StubAiClient.Scene;
import org.mybatis.jpetstore.dto.QuestionGenerationRequest;

/** Small offline branches. Only use a clear cue from the last reply, never echo arbitrary user text. */
final class CareFollowUp {
  private static final Pattern UNCLEAR = Pattern
      .compile("모르|몰라|글쎄|아무거나|아니|안\\s*(?:해|할|하|갈|가|둘|놓|사|살|맡|부탁|시켜|시킬|쓸|써|줘|줄|챙|기록|찍|기다|깔)|않(?!게)|없(?!이)|못|취소|싫|미정|말고");
  private static final Pattern TIME = Pattern
      .compile("(?<![0-9])(?:(?:오전|오후|아침|저녁|밤)\\s*)?(?:[01]?[0-9]|2[0-3])\\s*시(?!간)(?:\\s*(?:반|[0-5]?[0-9]\\s*분))?");
  private static final Pattern HELPER = Pattern.compile("가족|엄마|아빠|부모님|동생|언니|오빠|친구|이웃|펫시터|시터");
  private static final Pattern COST = Pattern.compile("결제|구매|주문|구입|진료비|진료를|병원에?\\s*갈|살게|살 거|비용을 내");
  private static final Pattern PLACE = Pattern.compile("거실|침실|안방|네 방|작은방|조용한 방|안쪽 방|소파 옆|침대 옆|창가|베란다|현관");

  private CareFollowUp() {
  }

  static boolean groomingReply(QuestionGenerationRequest request, String reply) {
    return request.getDayNumber() <= 3
        && ("CATS".equals(request.getCategoryId()) || "DOGS".equals(request.getCategoryId()))
        && !UNCLEAR.matcher(reply).find() && CareFocus.grooming(reply);
  }

  static String next(QuestionGenerationRequest request, String product, Scene scene, String reply) {
    int day = request.getDayNumber();
    boolean closing = request.getQuestionNumber() == 4;
    String fallback = closing ? scene.closing : scene.change;
    String answer = UNCLEAR.matcher(reply).find() ? "" : reply;
    answer = answer.replace("내 방", "네 방");
    if (AnimalScenes.homeCompanion(product, day) != null) {
      if (day == 1 && has(answer, "사진", "영상", "그림", "촬영", "그릴"))
        return closing ? "다음에도 오늘의 장면과 비교하려면 사진이나 영상에 어떤 정보를 함께 남길래?"
            : "사진과 영상은 찍힌 각도에 따라 내 모습이 달라 보여. 두 장면을 비교할 때 어떤 부분을 기준으로 삼을래?";
      return fallback;
    }

    String category = request.getCategoryId();
    boolean companion = "CATS".equals(category) || "DOGS".equals(category);
    if (day == 1 && !closing && Boolean.TRUE.equals(request.getHasExistingPet())) {
      String other = request.getExistingPetType();
      if (other == null || other.trim().isEmpty())
        other = "친구";
      String space = "내가 쉬는 곳";
      Matcher place = PLACE.matcher(answer);
      if (companion && place.find())
        space = place.group() + " 쪽 내 자리";
      else if (companion && answer.contains("담요"))
        space = "담요를 놓을 자리";
      return "너랑 먼저 살던 " + other + "도 내 기척을 느낄 수 있어. 처음엔 서로 마주치지 않도록 " + space + " 주변을 어떻게 나눌래?";
    }
    if (answer.isEmpty())
      return fallback;

    if (closing && (day == 3 || day == 5) && request.getMonthlyBudget() != null
        && !has(answer, "무료", "없이", "같이 살", "함께 살") && COST.matcher(answer).find()) {
      String action = has(answer, "병원", "진료") ? "병원에 간다면" : "오늘 생각한 방법을 쓰려면";
      return "한 달 돌봄 예산은 " + request.getMonthlyBudget() + "원이야. " + action + " 어떤 비용부터 알아둘래?";
    }

    if (groomingReply(request, answer)) {
      if (closing)
        return "내일도 내가 편하게 지내는지 보려면 평소에 움직이는 모습 중 어떤 점을 기억해 둘래?";
      if (day == 2)
        return "늦은 밤에 현관문이 열리면 불빛이 들고 발소리도 나. 내가 잠들어 있다면 어떻게 들어올래?";
      return "내가 잠깐 혼자 있고 싶을 수도 있어. 사람들이 지나는 길에서 떨어진 곳에 어떻게 쉴 자리를 만들어 줄래?";
    }

    if (day == 1 && companion) {
      Matcher place = PLACE.matcher(answer);
      if (has(answer, "물그릇", "물 그릇", "급수")) {
        String bowl = place.find() ? place.group() + " 쪽에 물그릇을 둔다면 " : "물그릇을 둔다면 ";
        return closing ? bowl + "밤에 혼자 찾아갈 수도 있어. 내일 아침엔 내가 새집에 익숙해졌는지 뭘 보고 알아챌래?"
            : bowl + "내가 쉬는 곳과 오가게 되겠네. 사람들이 지날 때도 편히 다니려면 어떤 길을 비워 둘래?";
      }
      if (has(answer, "담요", "방석", "매트")) {
        String bedding = answer.contains("담요") ? "담요" : answer.contains("방석") ? "방석" : "매트";
        return closing ? bedding + " 위에서 내가 편히 쉬는지 내일은 어떤 모습으로 알 수 있을까?"
            : bedding + " 옆으로 가족이 자주 오갈 수도 있어. 내가 쉬는 동안 발길이 닿지 않게 어느 쪽을 비워 둘래?";
      }
      if (place.find())
        return closing ? place.group() + " 쪽에서 내일도 편히 쉬려면 그대로 두고 싶은 건 뭐야?"
            : place.group() + " 쪽에서 쉬다가 물을 마시러 나올 수도 있어. 오가는 길에서 어떤 물건을 치워 두면 좋을까?";
      if (has(answer, "기다", "거리", "떨어져"))
        return closing ? "내가 스스로 다가올 때까지 기다린다면 어떤 몸짓이 보일 때 거리를 조금 좁혀 볼래?"
            : "거리를 두고 기다린다면 내가 숨었다가 다시 나올 수도 있겠어. 내 쪽으로 다가가기 전에 어떤 신호를 살펴볼래?";
    }

    if (day == 2) {
      Matcher helper = HELPER.matcher(answer);
      Matcher time = TIME.matcher(answer);
      if (helper.find()) {
        String who = helper.group();
        if (closing)
          return who + "와 네가 번갈아 나를 돌보는 날엔 평소와 달랐던 내 모습을 어떻게 서로 알려 줄래?";
        if ("DOGS".equals(category) && answer.contains("산책"))
          return who + "와 산책을 가면 내가 평소보다 일찍 멈출 수도 있어. 더 걷기 어려울 때 보이는 신호를 어떻게 알려 줄래?";
        return who + "에게 부탁한다면 같은 일을 두 번 하지 않도록 돌본 내용을 어떻게 주고받을래?";
      }
      if (time.find()) {
        if (has(answer, "전화", "문자", "카톡", "연락", "메시지"))
          return time.group() + "에 연락한다면 내 일과 중 어떤 내용을 " + (closing ? "다음에도 꼭 주고받을래?" : "먼저 물어볼래?");
        return closing ? time.group() + "에 맞춰 우리 일과를 바꾼다면 다음 날 내 모습에서 어떤 차이를 살펴볼래?"
            : time.group() + "에 나를 챙긴다면 집에 돌아올 때까지 간격이 달라지겠네. 돌아와서 내 상태를 살필 때 평소와 뭘 비교할래?";
      }
      if (has(answer, "문자", "연락", "전화", "메시지", "카톡"))
        return closing ? "다음에 늦는 날에도 바로 연락할 수 있게 내 일과 중 어떤 내용을 미리 적어 둘래?"
            : "연락할 때 내 평소 일과를 모르는 사람도 이해할 수 있게 어느 시간에 뭘 해 달라고 할래?";
      if (has(answer, "산책", "걷기") && "DOGS".equals(category))
        return closing ? "바쁜 날엔 나도 서둘러 걷다가 쉽게 지칠 수 있어. 다음에는 내 어떤 행동을 보고 돌아올 때를 정할래?"
            : "산책 중에 내가 자주 멈춰 냄새를 맡기도 해. 바쁜 날에도 서두르지 않게 어떤 길을 고를래?";
    }

    if (day == 3) {
      if (has(answer, "병원", "수의사", "진료"))
        return closing ? "나중에 상담할 때 오늘과 평소의 차이를 설명하려면 어떤 기록을 남겨 둘래?" : "병원에 내 상태를 설명할 때 평소와 달라진 시점을 어떻게 알려 줄래?";
      if (has(answer, "사진", "영상", "촬영", "찍을", "찍어"))
        return closing ? "사진이나 영상에서 본 변화가 내일까지 이어진다면 어떤 모습이 보일 때 도움을 구할래?"
            : "한 장면만으론 평소에도 그런지 알기 어려워. 주변이 조용해지면 내 움직임에서 어떤 차이를 살펴볼래?";
      if (has(answer, "기록", "메모", "일지"))
        return closing ? "내일도 이런 변화가 이어진다면 어떤 모습이 보일 때 도움을 구할래?" : "메모해 둔 모습이 평소와 얼마나 다른지 보려면 내 하루 중 어느 때와 비교해 볼래?";
    }

    if (day >= 4) {
      if (has(answer, "그늘", "차광", "커튼", "블라인드") && (day == 4 || day == 5))
        return closing ? "해가 움직여도 그늘이 남는지 내일은 어느 시간에 다시 살펴볼래?"
            : "해가 기울면 그늘 자리도 조금씩 옮겨 가. 내가 머무는 곳에 햇빛이 다시 닿는지 어떻게 살필래?";
      if (has(answer, "조명", "타이머", "불을 끄", "불을 꺼") && !companion)
        return closing ? "내 낮과 밤이 일정하게 이어지도록 조명 시간을 언제 다시 살펴볼래?"
            : "방 안의 불빛도 내 쪽으로 들어올 수 있어. 내가 쉬는 동안 조명과 주변 빛을 어떻게 나눠 관리할래?";
      if ("DOGS".equals(category) && has(answer, "산책", "걷기") && day == 5)
        return closing ? "날이 더우면 해가 져도 길에 열기가 남을 수 있어. 내일도 밖에 나가기 전에 무엇부터 살펴볼래?"
            : "산책길엔 그늘진 길과 해가 오래 드는 길이 있어. 나가기 전에 바닥이 뜨겁지 않은지 어떻게 살펴볼래?";
      if (day == 7 && companion && has(answer, "담요", "방석", "쿠션"))
        return closing ? "내일도 푹 쉴 수 있게 잠자리에서 어떤 점을 계속 살필래?" : "밤엔 바닥이 더 차가워질 수 있어. 내 잠자리를 찬바람이 덜 드는 곳에 두려면 어느 쪽이 좋을까?";
    }
    return fallback;
  }

  private static boolean has(String text, String... cues) {
    for (String cue : cues)
      if (text.contains(cue))
        return true;
    return false;
  }
}
