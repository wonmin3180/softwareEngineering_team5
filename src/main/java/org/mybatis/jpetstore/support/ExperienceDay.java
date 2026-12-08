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
package org.mybatis.jpetstore.support;

/** Fictional background details, separate from the reviewed animal care evidence. */
public final class ExperienceDay {
  private static final String[] SEASONS = { "GENERAL", "GENERAL", "GENERAL", "SPRING", "SUMMER", "AUTUMN", "WINTER" };
  private static final String[][] CUES = {
      { "네가 가방을 내려놓자 지퍼 소리가 났어.", "네 손에 들린 우산 끝에서 빗방울이 똑 떨어져.", "네가 살며시 문을 닫으니 주위가 조용해졌어." },
      { "아침부터 저녁 회의가 잡혔다는 연락이 왔어.", "오늘은 네가 타고 올 버스가 한참 돌아서 온대.", "아침에 네가 달력에 저녁 약속을 적어 뒀어." },
      { "어제랑 같은 시각에 네가 날 보러 왔어.", "네가 찍어 둔 어제 사진과 오늘 내 모습이 조금 달라.", "네가 늘 앉던 자리에서 오늘도 날 바라봐." },
      { "봄비가 그치고 창문에 빗방울이 맺혔어.", "창밖으로 꽃잎이 날아다녀.", "네 소매에 작은 꽃잎이 붙어 있어." },
      { "창밖에선 매미가 한창 울어.", "네가 가져온 찬 물병에 물방울이 맺혔어.", "밖에서는 아이들이 물놀이를 하고 있어." },
      { "바닥에 낙엽 그림자가 흔들려.", "네 옷깃에 단풍잎이 붙어 있어.", "밖에선 마른 잎이 바스락거려." },
      { "네가 목도리를 풀자 머리카락이 삐죽 솟았어.", "네 장갑에 붙은 눈송이가 녹고 있어.", "바깥에선 하얀 입김이 나와." } };

  private ExperienceDay() {
  }

  public static String season(int day) {
    if (day < 1 || day > SEASONS.length)
      throw new IllegalArgumentException("일차는 1~7이어야 합니다.");
    return SEASONS[day - 1];
  }

  /** Keep the same scene on retries, but rotate it between playthroughs and catalog items. */
  public static String sceneCue(Long experienceId, String itemId, int day) {
    return CUES[day - 1][variant(experienceId, itemId, day)];
  }

  public static int variant(Long experienceId, String itemId, int day) {
    String[] cues = CUES[day - 1];
    long seed = (experienceId == null ? 0L : experienceId) + (itemId == null ? 0 : itemId.hashCode());
    return (int) Math.floorMod(seed + day, (long) cues.length);
  }
}
