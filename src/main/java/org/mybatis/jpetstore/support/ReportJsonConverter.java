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

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;

import org.mybatis.jpetstore.dto.ReportFinding;

public class ReportJsonConverter {

  private static final TypeReference<List<ReportFinding>> FINDING_LIST_TYPE = new TypeReference<List<ReportFinding>>() {
  };

  private final ObjectMapper objectMapper = new ObjectMapper().enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

  public String toJson(List<ReportFinding> findings) {
    if (findings == null) {
      throw new IllegalArgumentException("변환할 리포트 항목 목록이 필요합니다.");
    }

    try {
      return objectMapper.writeValueAsString(findings);
    } catch (JsonProcessingException e) {
      throw new IllegalStateException("리포트 JSON 변환에 실패했습니다.", e);
    }
  }

  public List<ReportFinding> fromJson(String json) {
    if (json == null || json.trim().isEmpty()) {
      throw new IllegalArgumentException("읽을 리포트 JSON이 필요합니다.");
    }

    try {
      List<ReportFinding> findings = objectMapper.readValue(json, FINDING_LIST_TYPE);

      if (findings == null) {
        throw new IllegalStateException("리포트 JSON은 목록이어야 합니다.");
      }

      return findings;
    } catch (JsonProcessingException e) {
      throw new IllegalStateException("저장된 리포트 JSON을 읽지 못했습니다.", e);
    }
  }
}
