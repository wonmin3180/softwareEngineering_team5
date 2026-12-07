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

/** Offline story examples. Each first choice leads to its own scene, even without an API key. */
public class StubAiClient implements AiClient {
  private static final class Scene {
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
          .choice("이동장 옆에서 가만히 기다릴게", "네 양말이 이동장 문 바로 앞에 보여. 내가 코를 내밀면 넌 어떻게 해줄래?");

  private static final Scene FIRST_HELLO = new Scene("우리 집에서 보내는 첫 저녁이야. 넌 어떻게 인사할래?",
      "문밖에서 갑자기 초인종이 울려. 내가 있던 자리에서 잠깐 멈추면 넌 어떻게 해줄래?", "우리 첫 저녁이 저물어 가네. 처음부터 내 자리 주변에 뭘 하나 마련해 두고 싶어?")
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
      "해가 기울어도 나는 여전히 어제와 다른 자리에 있어. 지금은 뭘 해줄래?", "밤이 됐어. 다음에도 내 모습이 달라지면 오늘처럼 살펴볼 수 있게 뭘 남겨 둘래?")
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

  // FI-SW-02 is a wildlife observation experience at a professional facility.
  private static final Scene[] SHARK_DAYS = {
      new Scene("해양 관찰센터의 커다란 유리창 너머로 네가 보여. 내 어떤 모습부터 보고 싶어?", "물빛이 어두워지면서 내 모습이 잠깐 가려졌어. 다시 나타날 때까지 뭘 해 볼래?",
          "관찰실 문을 닫을 시간이야. 내일도 날 알아볼 수 있게 오늘 본 모습 중 뭘 남겨 둘래?")
              .choice("헤엄치는 길을 따라 눈을 움직일게", "내가 관찰창 한쪽에서 천천히 방향을 틀었어. 내가 지나간 길을 어떻게 그려 볼래?")
              .choice("지느러미의 움직임을 볼게", "푸른 물빛 사이로 내 등지느러미가 먼저 보여. 어느 순간을 수첩에 그려 볼래?")
              .choice("안내판의 그림과 비교해 볼게", "안내판에는 내 옆모습이 그려져 있어. 내가 옆으로 지날 때 어디를 눈여겨볼래?"),
      new Scene("오늘은 네가 관찰 시간에 조금 늦는대. 놓친 내 모습을 어떻게 만나 볼래?", "관찰실이 평소보다 일찍 문을 닫는대. 남은 시간엔 뭘 먼저 볼래?",
          "오늘의 관찰 일지가 한 장 더 늘었어. 다음에 늦을 때를 위해 안내 선생님과 뭘 약속해 둘래?")
              .choice("센터의 녹화 영상을 볼게", "영상 속 내가 화면 끝으로 헤엄쳐 가. 어떤 장면을 다시 돌려 볼래?")
              .choice("관찰 일지를 먼저 읽을게", "일지에 내가 지나간 시각이 적혀 있어. 어느 때의 기록을 찾아볼래?")
              .choice("안내 선생님께 물어볼게", "선생님이 오늘 아침 내 사진을 펼쳐 주셨어. 어떤 게 궁금해?"),
      new Scene("어제는 관찰창 앞으로 지나갔는데 오늘은 멀리서 크게 원을 그려. 뭘 먼저 살펴볼래?", "한 바퀴를 더 돌아도 창가에선 내 꼬리만 보여. 지금 보이는 걸 어떻게 기록할래?",
          "선생님이 오늘 그린 그림을 보러 오셨어. 내일 비교해 볼 수 있게 어떤 설명을 덧붙일래?")
              .choice("어제 그린 길과 비교해 볼게", "어제 네가 그린 선과 내가 멀어지기 시작했어. 어디에 표시를 남길래?")
              .choice("한 바퀴 도는 걸 기다려 볼게", "내가 바위 뒤로 사라졌다가 다시 보여. 어느 지점을 기준으로 삼을래?")
              .choice("다른 관찰창에서도 바라볼게", "옆 창에선 아까 안 보이던 바위가 보여. 여기선 내 모습이 어떻게 달라 보여?"),
      new Scene("봄맞이 대청소로 관찰창 앞에 안내 줄이 생겼어. 오늘은 어디서 날 볼래?", "청소가 길어져서 관찰실 일부가 더 닫힌대. 오늘 계획을 어떻게 바꿀래?",
          "봄 햇살이 다시 관찰창에 비쳐. 다음 방문 전에 센터에 뭘 물어볼래?").choice("열린 관찰창으로 갈게", "옆 창엔 아이들이 모여 있어. 어디에서 차례를 기다릴래?")
              .choice("영상실에서 관찰할게", "화면에 내가 위에서 내려다본 모습으로 나와. 어디에 앉아 볼래?")
              .choice("전시 지도를 살펴볼게", "지도에 돌아가는 길이 둘이나 있어. 어떤 기준으로 길을 고를래?"),
      new Scene("여름 햇살이 관찰 화면에 비쳐 내 모습이 흐릿해. 어떻게 다시 살펴볼래?", "관찰 영상이 잠깐 멈췄어. 기다리는 동안 내 바다에 대해 뭘 알아보고 싶어?",
          "해가 기울자 내 모습이 또렷해졌어. 다음번에 영상을 볼 때를 위해 뭘 기억해 둘래?")
              .choice("빛이 덜 드는 자리로 옮길게", "옆자리에서는 내 그림자가 먼저 보여. 어떤 순간을 기다릴래?")
              .choice("나중에 다시 영상을 볼게", "센터 시간표에 다음 상영 시각이 적혀 있어. 그때까지 뭘 둘러볼래?")
              .choice("해설을 들으면서 볼게", "해설에서 내가 사는 바다 이야기가 들려와. 어떤 장면과 연결해 볼래?"),
      new Scene("낙엽이 흩날리는 날, 네 친구들이 처음으로 관찰센터에 왔어. 날 어떻게 소개할래?", "다음 관람객이 벌써 도착했어. 친구들과 남은 시간을 어떻게 나눠 쓸래?",
          "친구들이 가을이 가기 전에 또 오고 싶대. 다음 관람 때 함께 지킬 약속을 하나 정해 볼래?")
              .choice("관찰창 앞에서 같이 볼게", "내 꼬리가 창 너머로 스쳐 지나가. 친구들에게 어디를 보라고 할래?")
              .choice("내가 그린 관찰 일지를 보여 줄게", "친구가 일지 속 선을 따라 손가락을 움직여. 어떤 날의 이야기를 들려줄래?")
              .choice("바다 보호 전시부터 둘러볼게", "전시장에 바다 사진이 여럿 걸려 있어. 어떤 사진으로 내 이야기를 시작할래?"),
      new Scene("눈 내리는 겨울 저녁, 센터의 관찰 화면이 꺼졌어. 오늘은 어떤 방법으로 날 만나 볼래?", "오늘은 화면이 다시 켜지지 않는대. 관찰 일지의 빈칸에 뭘 남길래?",
          "겨울 전시를 마칠 시간이야. 우리가 함께 본 바다를 위해 앞으로 어떤 일을 해 보고 싶어?")
              .choice("전에 봤던 사진을 꺼낼게", "사진 속 내 등 위로 물결 그림자가 일렁여. 어떤 순간이 떠올라?")
              .choice("관찰 노트를 펼칠게", "첫 장에는 우리가 처음 만난 날의 그림이 있어. 지금 그 옆에 뭘 더 그리고 싶어?")
              .choice("센터 해설을 들을게", "선생님이 바다 지도를 펼쳤어. 내 서식지에 관해 어떤 질문을 해 볼래?") };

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
    if (request.getCareMaterials().stream().anyMatch(material -> "FI-SW-02".equals(material.getSpeciesKey()))) {
      return SHARK_DAYS[request.getDayNumber() - 1];
    }
    switch (request.getDayNumber()) {
      case 1:
        return "CATS".equals(request.getCategoryId()) || "DOGS".equals(request.getCategoryId()) ? ARRIVAL : FIRST_HELLO;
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

  private String opening(QuestionGenerationRequest request, Scene scene) {
    String category = request.getCategoryId();
    if (request.getDayNumber() == 1) {
      String greeting = "안녕, 나는 " + request.getPetName() + "! ";
      if (scene == SHARK_DAYS[0])
        return "안녕, 나는 타이거샤크 " + request.getPetName() + "! " + scene.opening;
      if ("CATS".equals(category))
        return greeting + "이동장 밖으로 수염만 빼꼼 내밀었어. " + scene.opening;
      if ("DOGS".equals(category))
        return greeting + "이동장 문이 열리자 낯선 냄새가 나서 코를 킁킁거렸어. " + scene.opening;
      if ("FISH".equals(category))
        return greeting + "물속에서 지느러미를 살랑이니 네 모습이 비쳐. 넌 어떻게 인사할래?";
      if ("BIRDS".equals(category))
        return greeting + "횃대 위에서 고개를 갸웃했어. 넌 어떻게 인사할래?";
      if ("REPTILES".equals(category))
        return greeting + "은신처에서 고개를 살짝 내밀었어. 넌 어떻게 인사할래?";
      return greeting + scene.opening;
    }
    if (scene == LATE && request.getAbsenceRange() != null && request.getAbsenceRange().matches("[0-9]+([.][0-9]+)?")) {
      return "네가 열쇠를 챙기는 소리가 나. 평소엔 하루 " + request.getAbsenceRange() + "시간쯤 집을 비우는데 오늘은 귀가가 늦어진대. 우리 저녁은 어떻게 할까?";
    }
    if (scene == DIFFERENT) {
      if ("CATS".equals(category))
        return "아침 햇살이 방바닥에 길게 누웠어. 어제는 거기서 뒹굴었는데 오늘은 소파 밑에 있어. 넌 어디부터 살펴볼래?";
      if ("DOGS".equals(category))
        return "어제는 네가 양말을 꺼낼 때 발치까지 달려갔는데 오늘은 방석에서 고개만 들었어. 넌 어디부터 살펴볼래?";
      if ("REPTILES".equals(category))
        return "어제 이맘때는 은신처 밖에 있었는데 오늘은 입구에서 가만히 있어. 어디부터 살펴볼래?";
      if ("FISH".equals(category))
        return "어제는 이 시간에 물 한가운데를 헤엄쳤는데 지금은 가장자리에 있어. 넌 어디부터 살펴볼래?";
      if ("BIRDS".equals(category))
        return "어제 아침엔 이쪽 횃대에 있었는데 오늘은 반대편에 있어. 어디부터 살펴볼래?";
    }
    return scene.opening;
  }

  private String change(QuestionGenerationRequest request, Scene scene) {
    String answer = answerAt(request, 2);
    if (scene == SHARK_DAYS[0]) {
      if (answer.contains("그림") || answer.contains("그릴"))
        return "그림을 그리는 사이 내가 창 너머로 쏙 사라졌어. 다 못 그린 부분은 어떻게 해 둘래?";
      return scene.change;
    }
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
    if ((scene == DIFFERENT || scene == SUMMER) && request.getMonthlyBudget() != null
        && !answer.matches("(?s).*(무료|없이|안\\s*(할|사|살|가|주문|구매)|않|취소|대신|없어).*")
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
