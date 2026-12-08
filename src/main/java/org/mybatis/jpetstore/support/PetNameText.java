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

import java.text.Normalizer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Render references to the selected animal in generated prose, never in saved answers. */
public final class PetNameText {
  private static final Pattern NAME = Pattern.compile("\\[\\[PET_NAME\\]\\]([와과은는이가을를](?=\\s|$|[.,?!]))?");
  private static final Pattern DIALOGUE_NAME = Pattern
      .compile("\\[\\[PET_NAME\\]\\](?:이?(이랑|랑|[와과은는이가을를의])(?=\\s|$|[.,?!]))?");
  private final String name;
  private final boolean finalConsonant;
  private final String category;

  public PetNameText(String name, String categoryId, Boolean hasExistingPet) {
    this.name = name;
    finalConsonant = endsInConsonant(name);
    // A generic reference might be a housemate. Only resolve unambiguous openings.
    category = Boolean.TRUE.equals(hasExistingPet) ? null : categoryId;
  }

  private static boolean endsInConsonant(String name) {
    String normalized = Normalizer.normalize(name, Normalizer.Form.NFC);
    int last = normalized.codePointBefore(normalized.length());
    return last >= '가' && last <= '힣' && (last - '가') % 28 != 0;
  }

  public static String withPet(String name) {
    return name + (endsInConsonant(name) ? "과" : "와");
  }

  public String render(String text) {
    if (text == null)
      return null;
    String opening = genericOpening(text);
    if (opening != null)
      text = "[[PET_NAME]]와" + text.substring(opening.length());
    Matcher matcher = NAME.matcher(text);
    StringBuffer rendered = new StringBuffer();
    while (matcher.find()) {
      matcher.appendReplacement(rendered, Matcher.quoteReplacement(name + particle(matcher.group(1))));
    }
    return matcher.appendTail(rendered).toString();
  }

  /** The animal speaks in questions. Its name is shown separately on the screen. */
  public String question(String text) {
    if (text == null)
      return null;
    // These prefixes were added by previous clients. Never replace ordinary words
    // matching the nickname (for example, a pet named 하루 or 봄), or quoted speech.
    String greeting = "안녕, 나는 " + name + "! ";
    String sharkGreeting = "안녕, 나는 타이거샤크 " + name + "! ";
    if (text.startsWith(greeting))
      text = text.substring(greeting.length());
    else if (text.startsWith(sharkGreeting))
      text = "나는 타이거샤크야! " + text.substring(sharkGreeting.length());
    return dialogue(text, "나", "내");
  }

  /** A newly generated choice is spoken by the user, addressed to the animal. */
  public String choice(String text) {
    return dialogue(text, "너", "네");
  }

  private String dialogue(String text, String pronoun, String possessive) {
    String opening = genericOpening(text);
    // Previous questions could already have been personalized by render().
    String namedOpening = withPet(name);
    if (category != null && text.startsWith(namedOpening + " 함께"))
      opening = namedOpening;
    if (opening != null)
      text = pronoun + "와" + text.substring(opening.length());
    Matcher matcher = DIALOGUE_NAME.matcher(text);
    StringBuffer rendered = new StringBuffer();
    while (matcher.find()) {
      String suffix = matcher.group(1);
      String replacement = pronoun;
      if (suffix != null) {
        if ("이가".contains(suffix))
          replacement = possessive + "가";
        else if ("의".equals(suffix))
          replacement = possessive;
        else if (suffix.endsWith("랑"))
          replacement += "랑";
        else if ("와과".contains(suffix))
          replacement += "와";
        else
          replacement += "은는".contains(suffix) ? "는" : "를";
      }
      matcher.appendReplacement(rendered, replacement);
    }
    return matcher.appendTail(rendered).toString();
  }

  private String genericOpening(String text) {
    if ("CATS".equals(category) && text.startsWith("고양이와 함께"))
      return "고양이와";
    if ("DOGS".equals(category) && text.startsWith("강아지와 함께"))
      return "강아지와";
    if ("DOGS".equals(category) && text.startsWith("개와 함께"))
      return "개와";
    if ("FISH".equals(category) && text.startsWith("물고기와 함께"))
      return "물고기와";
    if ("BIRDS".equals(category) && text.startsWith("새와 함께"))
      return "새와";
    if ("REPTILES".equals(category) && text.startsWith("파충류와 함께"))
      return "파충류와";
    return null;
  }

  private String particle(String value) {
    if (value == null)
      return "";
    if ("와과".contains(value))
      return finalConsonant ? "과" : "와";
    if ("은는".contains(value))
      return finalConsonant ? "은" : "는";
    if ("이가".contains(value))
      return finalConsonant ? "이" : "가";
    return finalConsonant ? "을" : "를";
  }
}
