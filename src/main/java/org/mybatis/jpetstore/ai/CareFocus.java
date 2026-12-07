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

import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.mybatis.jpetstore.dto.GeneratedQuestion;
import org.mybatis.jpetstore.dto.PreviousTurn;
import org.mybatis.jpetstore.dto.QuestionGenerationRequest;

/** Recognize concrete decisions, not broad themes such as "observation" shared by a whole day. */
enum CareFocus {
  // @formatter:off
  GROOMING("빗질·털 손질", "빗질|브러[시쉬]|브러싱|빗어|빗겨|빗기|빗는|빗을|털.{0,10}(?:빗|관리|정리|손질|엉킴)|다음손질|엉킨털"),
  MEAL("먹이 주기", "먹이(?:를|는|주|줄|시간|양)|사료|급여|급식|밥(?:을|주|줄|시간|그릇)|식사시간"),
  WATER("마실 물 관리", "물그릇|급수|마실물|물을(?:갈|바꿔|채워|새로)"),
  WALK("산책", "산책|걷는길|걸으러|걸을시간"),
  PLAY("놀이", "장난감|놀이|놀아|같이놀|놀시간"),
  BEDDING("침구 배치", "담요|방석|매트|쿠션"),
  CLEAN("청소", "청소|세척|씻어|닦아|소독"),
  RECORD("기록 남기기", "기록(?:할|을남|해|하|에남)|메모|일지|사진.{0,8}찍|영상.{0,8}찍"),
  HELPER("돌봄 부탁", "부탁|맡길|맡겨|맡기|펫시터"),
  LIGHT("조명 조절", "조명|점등|소등|불을(?:켜|끄|꺼)"),
  WATER_QUALITY("수질 확인", "수질|물검사|물의상태");

  // @formatter:on

  private final String label;
  private final Pattern words;

  CareFocus(String label, String words) {
    this.label = label;
    this.words = Pattern.compile(words);
  }

  // An action in the setup ("빗질이 끝나면 ...") need not be the decision being asked about.
  private static final Pattern BACKGROUND = Pattern
      .compile("(?:하고나면|한뒤에?|하고나서|마치고|마치면|마친후|멈추고|끝내고|끝나고|끝나면|끝낸뒤|대신|한후에?|해준뒤|놓고나서|마친뒤|한다고했지|한다면|하다가)");
  private static final Pattern DETAIL = Pattern.compile("언제|몇시|몇분|얼마나자주|어떤도구|준비물|무슨도구|어떤방법|어떤빗|어느부위|어디부터빗");

  // A question can omit the action altogether, e.g. "그럼 어떤 도구를 쓸래?".
  private static final Pattern IMPLICIT_DETAIL = Pattern
      .compile("^(?:그럼|그러면|그때는|그건|그걸|그일은|그때|그렇게하려면)?(?:어떤도구|무슨도구|준비물|어떤방법|어떻게|몇시|몇분|얼마나자주|언제)"
          + "(?:로|를|을|은|는|에|부터|쯤|동안|씩|정도){0,4}(?:준비|챙|쓸|쓰|시작|해|할|하면|필요|좋|정할|골라|고를)");

  static boolean grooming(String text) {
    return GROOMING.words.matcher(compact(text)).find();
  }

  static boolean groomingCoveredBeforeToday(QuestionGenerationRequest request) {
    return request.getPreviousTurns().stream().anyMatch(turn -> turn.getDayNumber() < request.getDayNumber()
        && (grooming(turn.getQuestionText()) || grooming(turn.getAnswerText())));
  }

  private static String compact(String text) {
    return text == null ? "" : text.replaceAll("\\s+", "");
  }

  private static Set<CareFocus> actions(String compactText) {
    Set<CareFocus> result = EnumSet.noneOf(CareFocus.class);
    for (CareFocus action : values()) {
      if (action.words.matcher(compactText).find())
        result.add(action);
    }
    return result;
  }

  private static String decision(String text) {
    String all = compact(text).replaceFirst("[.。!?？！]+$", "");
    int end = Math.max(Math.max(all.lastIndexOf('.'), all.lastIndexOf('!')), all.lastIndexOf('。'));
    String question = all.substring(end + 1);
    Matcher transition = BACKGROUND.matcher(question);
    int start = 0;
    while (transition.find())
      start = transition.end();
    String focus = question.substring(start);
    // "빗질을 하기로 했구나. 어떤 도구를 쓸래?" still asks about the same action.
    if (actions(focus).isEmpty() && (DETAIL.matcher(focus).find() || IMPLICIT_DETAIL.matcher(focus).find())
        && !focus.matches(".*(?:쉴|쉬는|숨을|동선|몸짓|신호).*"))
      return all;
    return focus;
  }

  private static Set<CareFocus> covered(QuestionGenerationRequest input, int day) {
    Set<CareFocus> result = EnumSet.noneOf(CareFocus.class);
    for (PreviousTurn turn : input.getPreviousTurns()) {
      if (turn.getDayNumber() == day
          && (day < input.getDayNumber() || turn.getQuestionNumber() < input.getQuestionNumber())) {
        result.addAll(actions(decision(turn.getQuestionText())));
        result.addAll(actions(compact(turn.getAnswerText())));
      }
    }
    return result;
  }

  static Set<String> labels(QuestionGenerationRequest input, int day) {
    return covered(input, day).stream().map(action -> action.label)
        .collect(Collectors.toCollection(LinkedHashSet::new));
  }

  static boolean repeats(QuestionGenerationRequest input, GeneratedQuestion question) {
    if (repeats(input, question.getQuestionText()))
      return true;
    if (input.getQuestionNumber() != 1 || input.getDayNumber() == 1 || question.getOptions().isEmpty())
      return false;
    // A neutral opening can still force the same activity through every choice.
    Set<CareFocus> shared = covered(input, input.getDayNumber() - 1);
    if (input.getDayNumber() >= 4)
      shared.remove(WALK);
    for (String choice : question.getOptions()) {
      shared.retainAll(actions(decision(choice)));
    }
    return !shared.isEmpty();
  }

  static boolean repeats(QuestionGenerationRequest input, String candidate) {
    int day = input.getDayNumber();
    boolean opening = input.getQuestionNumber() == 1;
    int contextDay = opening ? day - 1 : day;
    String focus = decision(candidate);
    if (contextDay < 1 || focus.isEmpty())
      return false;
    for (PreviousTurn turn : input.getPreviousTurns()) {
      if (turn.getDayNumber() != contextDay)
        continue;
      if (focus.equals(decision(turn.getQuestionText())))
        return true;
      if (!opening && turn.getQuestionNumber() == input.getQuestionNumber() - 1
          && IMPLICIT_DETAIL.matcher(compact(candidate)).find() && !actions(compact(turn.getAnswerText())).isEmpty())
        return true;
    }
    Set<CareFocus> proposed = actions(focus);
    // Seasonal walks can involve heat, visibility and snow on successive days.
    if (opening && day >= 4)
      proposed.remove(WALK);
    return !proposed.isEmpty() && covered(input, contextDay).containsAll(proposed);
  }
}
