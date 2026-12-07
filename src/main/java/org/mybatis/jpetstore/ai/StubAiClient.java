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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

import org.mybatis.jpetstore.dto.GeneratedQuestion;
import org.mybatis.jpetstore.dto.PreviousTurn;
import org.mybatis.jpetstore.dto.QuestionGenerationRequest;
import org.mybatis.jpetstore.support.ExperienceDay;

/** Offline story examples. Each first choice leads to its own scene, even without an API key. */
public class StubAiClient implements AiClient {
  static final class Scene {
    final String opening;
    final Map<String, String> replies = new LinkedHashMap<>();
    final String change;
    final String closing;

    Scene(String opening, String change, String closing) {
      this.opening = opening;
      this.change = change;
      this.closing = closing;
    }

    Scene choice(String answer, String reply) {
      replies.put(answer, reply);
      return this;
    }
  }

  private static final Scene ARRIVAL = new Scene("넌 어디서 날 기다릴래?", "복도에서 발소리가 나자 내가 잠깐 멈칫했어. 넌 어떻게 해줄래?",
      "벌써 창밖이 어두워졌네. 우리 첫날을 다시 준비한다면 내 자리에 뭘 놓아 줄래?")
          .choice("조용한 방 문가에 앉아 있을게", "문틈으로 빛이 한 줄 들어와. 내가 그쪽으로 살짝 다가가면 넌 뭘 할래?")
          .choice("거실 소파에서 책을 읽으며 기다릴게", "소파 쪽에서 책장 넘기는 소리가 나면 내 귀가 쫑긋할 것 같아. 그때 어떻게 인사할래?")
          .choice("이동장 옆에서 가만히 기다릴게", "이동장 문턱에 앞발을 살짝 걸쳤어. 내가 한 발 나와 보면 어떻게 반겨 줄래?");

  private static final Scene UNPACKING = new Scene("짐을 푸는 동안 내 자리는 어디가 좋을까?", "갑자기 짐이 하나 더 도착했어. 상자를 들고 어느 쪽으로 지나갈래?",
      "이제 방이 한결 넓어졌어. 내일 아침에도 내 자리 옆에 뭘 남겨 두면 좋을까?")
          .choice("방 한쪽에 담요를 깔아 둘게", "담요 한쪽에 햇빛이 길게 들어와. 내가 가장자리를 살피는 동안 넌 어디에 앉을래?")
          .choice("짐이 오가지 않는 방을 비워 둘게", "열린 문 너머로 네가 가방을 정리하는 모습이 보여. 내 쪽을 힐끗 볼 때 어떻게 인사할래?")
          .choice("짐은 잠시 두고 여기서 같이 쉴게", "네가 바닥에 앉으니 내 눈높이와 가까워졌어. 내가 고개를 돌리면 넌 뭘 할래?");

  private static final Scene RAIN = new Scene("밖에선 빗소리가 들려. 첫 오후를 어떻게 같이 보낼까?",
      "잠잠해졌던 빗줄기가 다시 굵어져서 내가 귀를 쫑긋했어. 넌 어떻게 해줄래?", "빗소리가 잦아들고 있어. 다음 비 오는 날에도 내가 편히 쉴 수 있게 뭘 준비해 둘래?")
          .choice("빗소리가 작은 안쪽 방을 열어 둘게", "열린 방문 앞에서 잠깐 발걸음을 멈췄어. 넌 어디에서 기다려 줄래?")
          .choice("책을 읽으며 조금 떨어져 있을게", "네가 책장을 넘길 때마다 고개가 그쪽으로 돌아가. 내가 한 걸음 다가가면 뭘 할래?")
          .choice("젖은 우산을 치우고 바닥에 앉을게", "네가 앉은 곳까지 빗방울 자국이 이어져. 내가 그 길을 킁킁거리면 어떻게 반겨 줄래?");

  private static final Scene FIRST_HELLO = new Scene("넌 어떻게 인사할래?", "문밖에서 갑자기 초인종이 울려. 내가 있던 자리에서 잠깐 멈추면 넌 어떻게 해줄래?",
      "우리 첫 저녁이 저물어 가네. 처음부터 내 자리 주변에 뭘 하나 마련해 두고 싶어?")
          .choice("조금 떨어진 의자에 앉아 있을게", "네가 의자에 앉으면 내 쪽으로 긴 그림자가 드리워져. 어디쯤에서 날 바라볼래?")
          .choice("방 안을 조용하게 해줄게", "방이 조용해지면 시계 초침 소리까지 들리겠네. 그동안 넌 내 옆에서 뭘 할래?")
          .choice("평소처럼 책을 읽으며 곁에 있을게", "네가 책장을 넘기다 나랑 눈이 마주치면, 읽던 이야기를 어떻게 들려줄래?");

  private static final String VISIT_CHOICE = "익숙한 사람에게 잠깐 들러 달라고 할게";
  private static final Scene LATE = new Scene("현관에서 네 열쇠가 달랑거려. 오늘은 귀가가 늦어진다는데 우리 저녁은 어떻게 보낼까?",
      "저녁이 다 됐는데 네가 집에 올 시간이 한 시간 더 늦춰졌어. 우리 저녁을 어떻게 바꾸면 좋을까?", "이제 현관에 불이 켜졌어. 다음에 늦는 날엔 아침에 무슨 약속을 해두면 좋을까?")
          .choice("나가기 전에 저녁에 할 일을 나눠 둘게", "신발을 신기 전까지 시간이 조금 남았네. 지금 나랑 뭘 먼저 하고 갈래?")
          .choice(VISIT_CHOICE, "우리 집에 들를 사람에게 문자를 보낸다면 내 저녁시간에 대해 뭐라고 적을래?")
          .choice("오늘 일정을 바꿔서 중간에 들를게", "네가 잠깐 돌아오면 현관에서 열쇠 소리가 한 번 더 나겠네. 그때 나랑 뭘 할래?");

  private static final Scene DIFFERENT = new Scene("오늘은 아침 내내 다른 자리에 머물고 있어. 넌 어디부터 살펴볼래?",
      "조금 더 지켜봐도 어제와 달라진 모습이 그대로야. 지금은 뭘 해줄래?", "밤이 됐어. 다음에도 내 모습이 달라지면 오늘처럼 살펴볼 수 있게 뭘 남겨 둘래?")
          .choice("어제 이맘때 네 모습을 떠올려 볼게", "어제 이맘때 우리 같이 있던 순간을 떠올려 봐. 오늘 내 모습과 어떤 걸 비교해 볼래?")
          .choice("네가 쉬는 자리 주변을 둘러볼게", "내 자리 옆에 낯선 그림자가 길게 드리워져 있어. 넌 어디부터 들여다볼래?")
          .choice("잠깐 곁에서 네 움직임을 지켜볼게", "네가 조용히 바라보는 동안 내가 천천히 방향을 바꿔. 내 모습에서 뭘 더 보고 싶어?");

  private static final Scene SPRING = new Scene("봄맞이 대청소 날이야. 내 자리 앞에 빈 상자가 하나둘 쌓여. 어디부터 손댈까?",
      "금방 끝날 줄 알았던 정리가 저녁까지 이어진대. 그동안 우리 공간을 어떻게 나눠 쓸까?", "마지막 상자가 접히는 소리가 나. 다음 대청소 때도 어디만큼은 비워 두기로 할까?")
          .choice("상자를 현관 쪽으로 옮길게", "현관까지 가는 길이 내 자리 바로 앞을 지나네. 상자를 어느 쪽으로 들고 갈래?")
          .choice("네 자리에서 먼 쪽부터 정리할게", "방 건너편에는 책이랑 옷이 한가득이야. 내 곁이 한동안 조용하려면 뭘 먼저 옮길래?")
          .choice("청소를 잠시 멈추고 네 곁에 있을게", "상자 접는 소리가 잠깐 멎으면 네 얼굴이 잘 보일 것 같아. 다시 시작할 때 뭘 먼저 바꿀래?");

  private static final Scene SUMMER = new Scene("매미 소리가 한창인데 택배가 왔어. 늘 쓰던 돌봄용품과 모양이 좀 달라. 우리 어떻게 할까?",
      "평소 쓰던 물건은 오늘 바로 구할 수 없대. 우리 저녁 일과는 어떻게 이어 갈까?", "창밖에 매미 소리가 잦아들었네. 다음번 주문 전에 포장지에서 뭘 눈여겨볼래?")
          .choice("쓰던 것과 새것을 나란히 놓아 볼게", "두 상자를 나란히 놓으면 뒷면 그림이 서로 달라. 어떤 부분부터 비교해 볼래?")
          .choice("포장을 그대로 두고 판매처에 물어볼게", "상자 옆에 연락처가 적혀 있어. 내 일상에 맞는 물건인지 어떻게 물어볼래?")
          .choice("남아 있는 원래 물건부터 찾아볼게", "서랍을 열면 안쪽에 익숙한 포장지가 보여. 오늘 쓸 수 있을지 뭘 살펴볼래?");

  private static final Scene AUTUMN = new Scene("낙엽이 현관까지 날아왔네. 친구들이 놀러 오는데 내 자리 앞을 지나야 해. 어떻게 맞이할까?",
      "약속보다 일찍 벨이 울렸어. 지금 문 앞에 온 친구들에게 뭐라고 할래?", "손님들이 돌아가고 집이 조용해졌어. 다음에 또 놀러 올 땐 우리 어떤 약속을 해둘까?")
          .choice("현관에서 다른 길로 안내할게", "내 자리 옆으로는 가방을 든 채 지나가기 좁아 보여. 친구들을 어디로 안내할래?")
          .choice("오기 전에 네 자리를 미리 알려줄게", "친구가 내 모습을 가까이서 보고 싶대. 어떤 말로 내 자리를 소개할래?")
          .choice("손님들 앉을 자리를 바꿀게", "의자를 꺼내면 내 쪽으로 등받이가 쭉 늘어서겠네. 어떻게 놓으면 좋을까?");

  private static final Scene WINTER = new Scene("창밖엔 눈이 내리고 저녁이 됐어. 늘 쓰던 돌봄 도구가 오늘은 작동하지 않아. 어떻게 할까?",
      "아침까지 기다려야 새 도구를 받을 수 있대. 오늘 밤은 어떻게 보낼까?", "밤새 눈이 더 쌓일 것 같아. 다음에 또 이런 저녁이 오면 바로 꺼내 쓸 수 있게 뭘 마련해 둘래?")
          .choice("여분으로 둔 도구를 찾아볼게", "서랍 안에 모양이 비슷한 도구가 두 개야. 나한테 맞는 걸 어떻게 골라 볼래?")
          .choice("사용 설명서를 같이 펼쳐 볼게", "설명서 한쪽에 그림이 여러 개 있어. 어떤 부분부터 찾아볼래?")
          .choice("도움을 받을 수 있는 곳에 연락할게", "전화가 연결되면 내 일과 중 어떤 부분부터 이야기해 줄래?");

  private static final Scene POND_HELLO = new Scene("연못가에 네 모습이 비치자 내가 지느러미를 저으며 물가로 다가왔어. 어디에서 날 만나 볼래?",
      "바람에 수면이 일렁여 내 무늬가 잘 안 보여. 다시 눈이 마주칠 때까지 뭘 할래?", "연못에 노을이 비치네. 내일도 나를 알아볼 수 있게 오늘 어떤 모습을 그려 둘래?")
          .choice("연못가 벤치에 앉을게", "벤치에선 수면 위로 내 등만 살짝 보여. 내 무늬를 어떻게 기억해 둘래?")
          .choice("돌길을 따라 천천히 걸을게", "돌길 옆으로 내가 헤엄쳐 가니 잔물결이 번져. 어디에서 걸음을 멈춰 볼래?")
          .choice("나무 그늘에서 기다릴게", "그늘 속으로 내 꼬리가 살짝 들어왔어. 내가 돌아설 때 어디를 눈여겨볼래?");

  @Override
  public GeneratedQuestion generateQuestion(QuestionGenerationRequest request) {
    Scene scene = sceneFor(request);
    GeneratedQuestion question = new GeneratedQuestion();
    int number = request.getQuestionNumber();
    question.setAnswerType(number == 1 ? "choice" : "text");
    switch (number) {
      case 1:
        question.setQuestionText(opening(request, scene));
        question.setOptions(new ArrayList<>(scene.replies.keySet()));
        break;
      case 2:
        question.setQuestionText(scene.replies.getOrDefault(answerAt(request, 1), "네가 이야기한 대로 해 본다면 그다음엔 나랑 뭘 하고 싶어?"));
        break;
      case 3:
        question.setQuestionText(change(request, scene));
        break;
      case 4:
        question.setQuestionText(closing(request, scene));
        break;
      default:
        throw new IllegalArgumentException("문항 번호는 1~4여야 합니다.");
    }
    return question;
  }

  private Scene sceneFor(QuestionGenerationRequest request) {
    int day = request.getDayNumber();
    String product = productOf(request);
    Scene observation = AnimalScenes.observation(product, day);
    if (observation != null)
      return observation;
    if (day >= 4 && request.getCareMaterials().stream().anyMatch(m -> request.getSeason().equals(m.getSeason()))) {
      Scene seasonal = AnimalScenes.seasonal(product, request.getCategoryId(), day);
      if (seasonal != null)
        return seasonal;
    }
    switch (request.getDayNumber()) {
      case 1:
        if ("FI-FW-01".equals(product))
          return POND_HELLO;
        if ("CATS".equals(request.getCategoryId()) || "DOGS".equals(request.getCategoryId())) {
          int variant = ExperienceDay.variant(request.getExperienceId(), request.getItemId(), day);
          return variant == 0 ? UNPACKING : variant == 1 ? RAIN : ARRIVAL;
        }
        return FIRST_HELLO;
      case 2:
        return LATE;
      case 3:
        return DIFFERENT;
      case 4:
        return SPRING;
      case 5:
        return SUMMER;
      case 6:
        return AUTUMN;
      case 7:
        return WINTER;
      default:
        throw new IllegalArgumentException("일차는 1~7이어야 합니다.");
    }
  }

  private String productOf(QuestionGenerationRequest request) {
    if (request.getProductId() != null)
      return request.getProductId();
    // Older callers only identified the animal through the material list.
    return request.getCareMaterials().stream().map(m -> m.getSpeciesKey())
        .filter(key -> key != null && key.contains("-")).findFirst().orElse("");
  }

  private String opening(QuestionGenerationRequest request, Scene scene) {
    String product = productOf(request);
    String category = request.getCategoryId();
    if (scene == ARRIVAL || scene == UNPACKING || scene == RAIN || scene == FIRST_HELLO) {
      String detail = firstMeeting(product, category);
      return request.getSceneCue() + " " + detail + " " + scene.opening;
    }
    if (scene == LATE) {
      String hours = request.getAbsenceRange();
      String usual = "";
      if (hours != null && hours.matches("[0-9]+([.][0-9]+)?"))
        usual = "평소엔 하루 " + hours + "시간쯤 집을 비우는데 ";
      else if ("under2".equals(hours))
        usual = "평소엔 두 시간도 안 돼서 돌아오는데 ";
      else if ("2to5".equals(hours))
        usual = "평소엔 두 시간에서 다섯 시간쯤 집을 비우는데 ";
      else if ("over5".equals(hours))
        usual = "평소에도 다섯 시간 넘게 집을 비우는데 ";
      return request.getSceneCue() + " " + usual + "오늘은 더 늦겠네. " + evening(product, category);
    }
    if (scene == DIFFERENT)
      return request.getSceneCue() + " " + changedRoutine(product) + " 넌 뭘 먼저 살펴볼래?";
    return scene.opening;
  }

  private String firstMeeting(String product, String category) {
    switch (product) {
      case "K9-BD-01":
        return "얼굴 주름 사이로 눈을 깜빡이다가 시원한 바닥에 배를 댔어.";
      case "K9-PO-02":
        return "이동장 밖으로 고개를 내미니 곱슬곱슬한 귀털이 문에 살짝 스쳐.";
      case "K9-DL-01":
        return "점박이 앞발을 문턱에 올리고 방 안을 한 바퀴 눈으로 훑었어.";
      case "K9-RT-01":
        return "장난감을 입에 꼭 문 채로 이동장 밖을 기웃거려.";
      case "K9-RT-02":
        return "이동장 문틈으로 코를 내밀었더니 낯선 냄새가 여기저기서 나.";
      case "K9-CW-01":
        return "내 작은 앞발 옆으로 조그만 공이 또르르 굴러왔어.";
      case "FL-DSH-01":
        return "이동장 문이 열리자 저 위 선반으로 자꾸 눈이 가.";
      case "FL-DLH-02":
        return "이동장 바닥에 긴 털을 늘어뜨리고 코끝만 빼꼼 내밀었어.";
      case "FI-SW-01":
        return "수조 바위틈에서 지느러미를 살랑이며 네 쪽으로 나왔어.";
      case "FI-FW-02":
        return "수초 사이에서 지느러미를 흔들다 탁 트인 수조 앞으로 나왔어.";
      case "AV-CB-01":
        return "횃대에 앉아 네가 내는 소리를 듣고 나도 짧게 소리를 내 봤어.";
      case "AV-SB-02":
        return "반대편 횃대까지 포르르 날아가 네 쪽을 바라봤어.";
      case "RP-LI-02":
        return "사육장 안 높은 가지 위에서 고개를 돌려 네 쪽을 봤어.";
      default:
        if ("FISH".equals(category))
          return "물속에서 지느러미를 살랑이니 네 모습이 비쳐.";
        if ("BIRDS".equals(category))
          return "횃대 위에서 고개를 갸웃했어.";
        if ("REPTILES".equals(category))
          return "은신처에서 고개를 살짝 내밀었어.";
        return "이동장 문틈으로 바깥을 살짝 내다봤어.";
    }
  }

  private String evening(String product, String category) {
    if ("FI-FW-01".equals(product))
      return "해가 지기 전에 연못가에서 만나던 우리 시간은 어떻게 할까?";
    if ("FISH".equals(category))
      return "늘 수조 불이 꺼지기 전에 날 보러 왔는데 오늘은 어떻게 할까?";
    if ("BIRDS".equals(category))
      return "내가 횃대에서 잠들 무렵엔 방을 어떻게 조용하게 해줄래?";
    if ("REPTILES".equals(category))
      return "저녁에 내 사육장 온도를 살피던 일은 어떻게 할까?";
    if ("DOGS".equals(category))
      return "우리 저녁 산책은 어떻게 할까?";
    if ("FL-DLH-02".equals(product))
      return "저녁마다 같이 보내던 빗질 시간은 어떻게 할까?";
    return "우리 저녁 놀이는 어떻게 할까?";
  }

  private String changedRoutine(String product) {
    switch (product) {
      case "K9-BD-01":
        return "늘 뽀송하던 내 코 옆 주름에 오늘은 물기가 남아 있어.";
      case "K9-PO-02":
        return "어제는 빗이 쑥 지나갔는데 오늘은 귀밑 곱슬털에 걸려.";
      case "K9-DL-01":
        return "어제는 마당을 몇 바퀴나 뛰었는데 오늘은 한 바퀴 돌고 그늘에 앉았어.";
      case "K9-RT-01":
        return "늘 네 발치까지 물어 오던 공을 오늘은 중간에 내려놨어.";
      case "K9-RT-02":
        return "평소엔 숨겨 둔 장난감을 금방 찾는데 오늘은 문 앞에서만 킁킁거려.";
      case "K9-CW-01":
        return "잘 밀고 놀던 작은 퍼즐이 오늘은 내 앞발에 닿을 때마다 미끄러져.";
      case "FL-DSH-01":
        return "평소엔 선반 위에서 널 맞았는데 오늘은 한 칸 아래에서 올려다보고 있어.";
      case "FL-DLH-02":
        return "빗질을 하다 보니 옆구리의 긴 털이 한 군데 뭉쳐 있어.";
      case "FI-FW-01":
        return "어제는 연못가로 바로 다가왔는데 오늘은 수면 아래로 내 무늬만 살짝 보여.";
      case "FI-FW-02":
        return "어제는 네가 다가오면 수조 앞으로 나왔는데 오늘은 수초 사이에 머물러.";
      case "FI-SW-01":
        return "평소엔 바위 사이를 누볐는데 오늘은 한쪽 틈에서만 빙빙 돌아.";
      case "AV-CB-01":
        return "어제는 네 콧노래를 흉내 냈는데 오늘은 나무 장난감만 톡톡 두드려.";
      case "AV-SB-02":
        return "평소엔 양쪽 횃대를 오갔는데 오늘은 짧은 거리만 날고 있어.";
      case "RP-LI-02":
        return "어제 낮엔 위쪽 가지에서 볕을 쬈는데 오늘은 아래쪽 가지에 머물러.";
      default:
        return "어제와 달리 오늘은 한쪽 구석에 가만히 있어.";
    }
  }

  private String change(QuestionGenerationRequest request, Scene scene) {
    String answer = answerAt(request, 2);
    if (request.getDayNumber() == 1 && "FI-SW-02".equals(productOf(request))) {
      if (answer.contains("그림") || answer.contains("그릴"))
        return "그림을 그리는 사이 내가 창 너머로 쏙 사라졌어. 다 못 그린 부분은 어떻게 해 둘래?";
      return scene.change;
    }
    if (request.getDayNumber() == 1 && "RP-SN-01".equals(productOf(request)))
      return scene.change;
    if (request.getDayNumber() == 1 && Boolean.TRUE.equals(request.getHasExistingPet())) {
      String housemate = request.getExistingPetType();
      if (housemate == null || housemate.trim().isEmpty())
        housemate = "친구";
      return "옆방에는 너랑 먼저 살던 " + housemate + "도 있구나. 처음 서로의 기척을 느끼는 이 순간, 넌 어떻게 해줄래?";
    }
    if (scene == ARRIVAL && answer.contains("담요"))
      return "담요 끝이 바람에 살짝 들썩여서 내 눈이 그쪽으로 갔어. 넌 어떻게 해줄래?";
    if (scene == ARRIVAL && answer.contains("기다"))
      return "조금 더 가까이 가 보려는데 복도에서 덜컹 소리가 났어. 넌 어디서 기다려 줄래?";
    if (scene == LATE && VISIT_CHOICE.equals(answerAt(request, 1))) {
      return "저녁에 들러 줄 사람이 없다면 우리 일과를 어떻게 바꿔 볼까?";
    }
    if (scene == SPRING && answer.contains("상자"))
      return "상자를 둘 자리에 아직 짐이 가득하네. 내가 쉬는 동안 어디에 두면 좋을까?";
    if (scene == AUTUMN && answer.contains("의자"))
      return "친구가 한 명 더 온대. 의자를 하나 더 놓으려면 자리를 어떻게 바꿀까?";
    return scene.change;
  }

  private String closing(QuestionGenerationRequest request, Scene scene) {
    String answer = answerAt(request, 3);
    if ((scene == DIFFERENT || request.getDayNumber() == 5 && AnimalScenes.observation(productOf(request), 5) == null)
        && request.getMonthlyBudget() != null && !answer.matches("(?s).*(무료|없이|안\\s*(할|사|살|가|주문|구매)|않|취소|대신|없어).*")
        && answer.matches("(?s).*(비용|결제|구매|주문|구입|진료비|진료를|병원에\\s*갈|살게|살 거).*")) {
      return "우리 가계부에 한 달 돌봄비로 " + request.getMonthlyBudget() + "원이 적혀 있어. 오늘 같은 날을 위해 어떤 비용을 미리 알아두면 좋을까?";
    }
    if (scene == ARRIVAL && answer.contains("기다"))
      return "어느새 밤이야. 우리 처음 만난 날처럼 천천히 서로를 알아갈 수 있게 집에 어떤 자리를 마련해 둘래?";
    if (scene == DIFFERENT && answer.contains("병원"))
      return "다음에 병원에 연락할 때 오늘 내 모습을 떠올릴 수 있게 뭘 적어 둘래?";
    if (scene == LATE && answer.contains("연락"))
      return "다음에 또 늦는 날엔 언제쯤 연락하기로 미리 약속해 둘까?";
    return scene.closing;
  }

  private String answerAt(QuestionGenerationRequest request, int number) {
    for (PreviousTurn turn : request.getPreviousTurns()) {
      if (turn.getDayNumber() == request.getDayNumber() && turn.getQuestionNumber() == number) {
        return turn.getAnswerText() == null ? "" : turn.getAnswerText().trim();
      }
    }
    return "";
  }
}
