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

  private static final Scene ARRIVAL = new Scene("내가 스스로 나와 쉴 수 있게 어디를 비워 줄래?",
      "문턱에 앞발을 올렸다가 다시 안으로 들어왔어. 내가 오가며 익숙해지도록 어느 길을 비워 둘까?",
      "밤이 되니 집이 한결 조용해졌어. 내일도 내가 스스로 쉴 곳을 찾아갈 수 있게 오늘처럼 어떤 공간을 남겨 둘래?")
          .choice("조용한 방 한쪽을 비워 둘게", "방 한쪽에서 쉬다가 물을 마시러 간다면 사람들 발길과 겹칠 수 있어. 물그릇은 어디에 놓아 줄래?")
          .choice("소파 옆에 가려진 자리를 만들게", "소파 옆에 몸을 숨기면 네가 일어설 때 바로 옆으로 지나가게 돼. 내가 놀라지 않게 지나는 길을 어떻게 나눌까?")
          .choice("이동장 앞을 넓게 비워 둘게", "이동장에서 나왔다가 다시 들어가고 싶을 수도 있어. 문 앞을 비워 둔 채 내 쉴 자리를 어디에 마련할래?");

  private static final Scene UNPACKING = new Scene("짐을 푸는 동안 어디서 마음 놓고 쉴 수 있을까?",
      "짐을 정리하는 동안 나는 조용한 구석과 방 입구를 오가고 있어. 내가 편하게 드나들려면 어느 쪽을 비워 둘까?",
      "내일 아침에도 사람들이 바쁘게 오갈 거야. 오늘 정리한 공간 중 내 쉼터로 계속 쓸 곳은 어디야?")
          .choice("방 한쪽에 담요를 깔아 둘게", "담요를 깔려는 방에 햇빛이 드는 곳과 그늘진 곳이 있어. 내가 더우면 그늘로 갈 수 있게 어느 길을 비워 둘래?")
          .choice("짐이 오가지 않는 방을 비워 둘게", "그 방에 있으면 짐을 푸는 동안에도 조용히 쉴 수 있겠어. 혼자 물을 마시러 가는 길은 어떻게 마련할래?")
          .choice("이동장 주변부터 정리할게", "이동장 옆에 끈이 달린 포장재와 빈 상자가 보여. 내가 나와도 안전하도록 뭘 먼저 치울래?");

  private static final Scene RAIN = new Scene("빗소리가 낯선 내가 편하게 쉬려면 어디가 좋을까?",
      "빗줄기가 잦아들자 내가 코를 내밀고 주변을 살펴봐. 스스로 나왔다가 다시 쉴 수 있으려면 어디를 비워 둘까?",
      "비가 그치고 집이 조용해졌어. 내가 이곳에서 한결 편해졌는지 내일은 어떤 모습을 살펴볼래?")
          .choice("빗소리가 작은 안쪽 방을 열어 둘게", "안쪽 방으로 들어가면 현관 소리는 멀어져. 내가 방을 나서지 않아도 물을 마시려면 어디에 그릇을 둘래?")
          .choice("창문에서 떨어진 곳에 쉴 자리를 만들게", "창가에서 먼 곳으로는 식탁 밑과 방 한쪽이 있어. 사람들 발길이 덜 닿는 곳을 어떻게 고를래?")
          .choice("젖은 현관과 쉴 곳을 나눠 둘게", "비에 젖은 우산에서 물이 떨어져. 젖은 바닥을 밟지 않고도 내가 돌아다닐 수 있게 우산은 어디에 둘래?");

  private static final Scene FIRST_HELLO = new Scene("낯선 집에서 내가 평소처럼 움직일 수 있게 주변을 어떻게 정리할래?",
      "사람들이 잠시 멀어지니까 내가 다시 움직이기 시작해. 가족이 자주 오가는 길과 내 자리를 어떻게 나눌래?",
      "이제 우리 집도 조용해졌어. 내가 새 환경에 익숙해지는지 내일 같은 시간에 어떤 모습을 비교해 볼래?")
          .choice("사람들이 자주 지나는 길을 바꿀게", "지나는 길을 바꾼다면 평소에도 가족들이 내 앞을 덜 오가겠네. 내 옆을 지나지 않고 자주 쓰는 물건을 어디서 꺼내게 할래?")
          .choice("근처의 큰 소리를 줄일게", "내 주변에서는 TV 소리와 의자 끄는 소리가 번갈아 들려. 어떤 소리부터 어떻게 줄일래?")
          .choice("조금 떨어져서 움직임을 살필게", "가까이 다가올 때와 멀리 있을 때의 내 움직임이 다를 수 있어. 내가 하던 일을 멈추면 거리를 어떻게 조절할래?");

  private static final Scene POND_HELLO = new Scene("연못가에 네 그림자가 비치자 내가 지느러미를 저으며 물가로 다가왔어. 내 평소 모습을 알려면 어디부터 살펴볼래?",
      "물결이 잔잔해져서 연못 가장자리와 깊은 곳이 함께 보여. 내가 자주 머무는 곳을 어떻게 구분해 둘래?", "해가 지니 물속이 잘 안 보여. 내일도 비슷한 조건에서 날 살필 수 있는 시간은 언제야?")
          .choice("물빛과 수면의 움직임을 살필게", "연못 한쪽에서는 물결이 일고 다른 쪽은 잔잔해. 평소와 비교하려면 물이 순환하는 곳에서 어떤 모습을 기억해 둘래?")
          .choice("다가갈 때 네 반응을 살필게", "네 그림자가 수면에 닿으면 내가 잠깐 멀어질 수도 있어. 나를 놀라게 하지 않고 반응을 살필 위치는 어디가 좋을까?")
          .choice("네가 자주 헤엄치는 길을 기록할게", "내가 그늘에서 열린 물가까지 오가는 길이 보여. 내가 물가에 가까이 올 때 네 그림자가 드리우지 않게 어디에 서서 볼래?");

  private static final Scene DIFFERENT = new Scene("어제와 달리 오늘은 한쪽 구석에 머물러. 평소와 달라진 원인을 짐작하기 전에 뭘 살펴볼래?",
      "주위가 조용해져도 나는 같은 자리에 있어. 평소 일과와 비교하려면 지금 무엇을 기록할래?", "내일도 이 모습이 이어진다면 전문가에게 설명할 수 있게 어떤 변화를 남겨 둘래?")
          .choice("어제 같은 시간의 기록과 비교할게", "어제 기록엔 쉬던 위치와 움직인 시간이 남아 있어. 오늘은 어떤 차이가 보이면 더 살펴볼래?")
          .choice("쉬는 자리 주변을 살필게", "내 자리 옆으로 낯선 그림자가 드리워져 있어. 빛이 드는 방향이 어제와 어떻게 달라졌는지 어디서 살펴볼래?")
          .choice("평소처럼 움직이는지 살필게", "지금은 익숙한 자리에서 좀처럼 벗어나지 않아. 움직임이 줄었는지 비교하려면 어떤 일과를 기준으로 삼을래?");

  private static final Scene PERSIAN_EVENING = new Scene("평소 저녁이면 네가 천천히 굴려 주는 공을 기다려. 늦는 오늘은 우리 놀이를 어떻게 맞출까?",
      "공이 지나가도 나는 방석에 누워 눈으로만 따라가. 내 쪽에서 다시 다가올 때까지 어느 자리를 조용히 비워 둘래?",
      "다음에도 늦는 날엔 내가 먼저 다가오는지, 누워 쉬는지에 따라 저녁 일과를 어떻게 바꿔 줄래?")
          .choice("나가기 전에 잠깐 같이 놀게", "난 공을 한참 바라보다가 뒤늦게 따라가기도 해. 외출 전에 서두르지 않으려면 네 일 중 뭘 미리 해 둘래?")
          .choice("익숙한 사람에게 들러 달라고 할게", "누가 찾아오면 난 상자 안에서 가만히 밖을 보곤 해. 그럴 땐 기다려 달라고 어떤 신호를 알려 줄래?")
          .choice("집에 와서 네가 깨어 있으면 놀게", "늦은 밤엔 가족들도 자고 있을 거야. 공이 굴러가도 발소리가 덜 울리는 곳은 어디야?");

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
        question.setQuestionText(replyToChoice(request, scene));
        break;
      case 3:
      case 4:
        String next = CareFollowUp.next(request, productOf(request), scene, answerAt(request, number - 1));
        // A concrete cue can be background for the next decision without becoming the same task again.
        if (CareFocus.repeats(request, next))
          next = number == 3 ? scene.change : scene.closing;
        question.setQuestionText(next);
        break;
      default:
        throw new IllegalArgumentException("문항 번호는 1~4여야 합니다.");
    }
    return question;
  }

  private String replyToChoice(QuestionGenerationRequest request, Scene scene) {
    String first = answerAt(request, 1);
    String reply = scene.replies.get(first);
    if (reply != null)
      return reply;
    // Live or previously saved choices need not match the current offline wording.
    if (CareFollowUp.groomingReply(request, first))
      return "내가 네 손에서 살짝 물러설 수도 있어. 내가 더 쉬고 싶은지 어떤 몸짓을 보고 알아챌래?";
    if (AnimalScenes.observation(productOf(request), request.getDayNumber()) != null)
      return "센터의 기록에는 같은 날의 여러 장면이 있어. 내 모습을 비교할 때 어느 시각의 기록을 기준으로 삼을래?";
    if (request.getDayNumber() == 2) {
      if (first.contains("들러") || first.contains("부탁"))
        return "대신 들러 줄 사람이 내 저녁 일과를 놓치지 않게 어떤 내용을 전할래?";
      return "오늘은 내가 평소보다 오래 기다릴 수도 있어. 평소 일과 중 시간을 바꾸기 어려운 건 어떻게 챙길래?";
    }
    if (request.getDayNumber() == 3)
      return "지난번 같은 시간과 비교해 보면 내 일과 중 어떤 변화가 보일 때 도움을 구할래?";
    return "내가 쉬는 자리 근처로 사람들이 오가고 있어. 조용히 지낼 공간을 남겨 두려면 어떤 동선을 바꾸면 좋을까?";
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
        return evening(product, request.getCategoryId());
      case 3:
        Scene change = ChangeScenes.forProduct(product, CareFocus.groomingCoveredBeforeToday(request));
        return change == null ? DIFFERENT : change;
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
    if (request.getDayNumber() == 2 && AnimalScenes.observation(product, 2) == null) {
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
      return request.getSceneCue() + " " + usual + "오늘은 더 늦겠네. " + scene.opening;
    }

    return scene.opening;
  }

  private String firstMeeting(String product, String category) {
    switch (product) {
      case "K9-BD-01":
        return "주름진 코를 킁킁거리다가 시원한 바닥에 배를 댔어.";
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

  private Scene evening(String product, String category) {
    if ("FI-FW-01".equals(product))
      return routine("해가 지기 전에 연못 물과 내 움직임을 살피던 시간은 어떻게 할까?", "연못을 살피는 시간", "물의 흐름과 내가 주로 머무는 위치", "평소와 다르게 헤엄치는지",
          "연못 한쪽엔 잔물결이 일고 다른 쪽은 잔잔해. 평소와 물 흐름이 달라졌는지 어느 곳을 기준으로 비교할래?");
    if ("FISH".equals(category))
      return routine("수조 불이 꺼지기 전에 내 움직임과 물 상태를 살피던 일은 어떻게 할까?", "수조를 살피는 시간", "수조 조명과 물의 흐름",
          "불이 꺼지기 전 내 움직임이 평소와 같은지", "조명이 꺼지면 수조 안이 잘 안 보여. 불을 다시 켜지 않고도 물의 흐름을 살피려면 어디를 볼래?");
    if ("BIRDS".equals(category))
      return routine("내가 횃대에서 잠들 무렵엔 거실 불과 소리를 어떻게 줄여 줄래?", "거실을 조용하게 만드는 시간", "거실 조명과 TV 소리", "내가 횃대에서 쉴 때 방이 조용한지",
          "내가 횃대에서 쉬는 시간에도 거실에선 TV 소리가 날 수 있어. 밤에는 거실을 어떻게 써 볼까?");
    if ("REPTILES".equals(category))
      return routine("저녁에 내 사육장 온도를 살피던 일은 어떻게 할까?", "사육장 온도를 살피는 시간", "따뜻한 쪽과 서늘한 쪽의 온도", "저녁에 사육장 온도가 평소와 비슷한지",
          "위쪽 가지와 바닥 쪽은 온도가 다를 수 있어. 평소와 달라진 곳이 있는지 비교하려면 어느 지점들을 기록할래?");
    if ("DOGS".equals(category))
      return routine("늘 저녁이면 산책 줄 앞에서 널 기다리는데 오늘 산책은 어떻게 할까?", "산책 시간", "평소 걷는 길과 쉬는 지점", "내가 평소처럼 걷는지",
          "나는 산책 중에 냄새를 맡느라 한곳에 오래 머물기도 해. 시간이 빠듯한 날에도 서두르지 않으려면 어떤 길을 고를래?");
    if ("FL-DLH-02".equals(product))
      return PERSIAN_EVENING;
    return routine("늘 저녁이면 장난감을 들고 오던 널 기다리는데 오늘 놀이는 어떻게 할까?", "놀이 시간", "익숙한 장난감과 평소 노는 방식", "내가 쉬고 싶어 하는지",
        "공을 쫓다가도 중간에 내가 옆으로 누울 수 있어. 내가 방해받지 않고 쉬도록 어디를 비워 둘래?");
  }

  private Scene routine(String question, String activity, String handover, String signal, String clue) {
    return new Scene(question, clue, "다음에도 네가 늦는다면 오늘 살펴본 내 모습 중 어떤 변화를 눈여겨볼래?")
        .choice(activity + "을 외출 전으로 옮길게", "내 일과가 네 외출 준비와 겹치겠네. 집을 나서기 전에 서두르지 않도록 네 할 일 중 뭘 미리 해 둘래?")
        .choice("익숙한 사람에게 잠깐 들러 달라고 할게", "대신 와 줄 사람에게 " + handover + " 이야기를 해 주면 좋겠어. 평소 내 일과 중 어떤 부분을 꼭 전할래?")
        .choice("일정을 조정해서 평소 시간에 들를게", "평소 시간에 맞춰 잠깐 돌아온다면 시간이 넉넉하진 않겠어. " + signal + " 어떻게 살필래?");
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
