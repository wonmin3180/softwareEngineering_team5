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

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.mybatis.jpetstore.dto.ReportFinding;

class ReportJsonConverterTest {

  private final ReportJsonConverter converter = new ReportJsonConverter();

  @Test
  void preservesTextAndEvidenceAfterRoundTrip() {
    ReportFinding finding = new ReportFinding();
    finding.setDescription("“콩이”를 위한 \"조용한 공간\"\n준비 계획이 있어요.");
    finding.setCheckQuestion("공간을 언제 준비할 수 있나요?");
    finding.setEvidenceQuestionIds(Arrays.asList(101L, 102L));

    String json = converter.toJson(Arrays.asList(finding));
    List<ReportFinding> restored = converter.fromJson(json);

    assertEquals(1, restored.size());
    assertEquals(finding.getDescription(), restored.get(0).getDescription());
    assertEquals(finding.getCheckQuestion(), restored.get(0).getCheckQuestion());
    assertEquals(finding.getEvidenceQuestionIds(), restored.get(0).getEvidenceQuestionIds());
  }

  @Test
  void preservesEmptyList() {
    String json = converter.toJson(Collections.emptyList());

    assertEquals("[]", json);
    assertTrue(converter.fromJson(json).isEmpty());
  }

  @Test
  void rejectsMalformedJson() {
    assertThrows(IllegalStateException.class, () -> converter.fromJson("[broken"));
  }

  @Test
  void rejectsJsonNull() {
    assertThrows(IllegalStateException.class, () -> converter.fromJson("null"));
  }

  @Test
  void rejectsTrailingJsonValue() {
    assertThrows(IllegalStateException.class, () -> converter.fromJson("[] []"));
  }
}