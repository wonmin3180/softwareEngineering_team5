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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;

import org.mybatis.jpetstore.dto.ReportGenerationContext;

/** Offline request preparation only; not a ReportAiClient or Spring bean. */
public final class OpenAiReportRequestBuilder {
  private final ObjectMapper mapper = new ObjectMapper();
  private final ReportPromptBuilder prompts = new ReportPromptBuilder();

  public ObjectNode build(OpenAiReportConfig config, ReportGenerationContext context) {
    if (!config.isEnabled()) {
      throw new IllegalStateException("OpenAI report generation is disabled");
    }
    ObjectNode request = mapper.createObjectNode();
    request.put("model", config.getModel());
    request.put("store", false);
    request.put("max_output_tokens", config.getMaxOutputTokens());
    if (!config.getReasoningEffort().isEmpty()) {
      request.putObject("reasoning").put("effort", config.getReasoningEffort());
    }
    ArrayNode input = request.putArray("input");
    input.addObject().put("role", "system").put("content", prompts.fixedInstructions());
    input.addObject().put("role", "user").put("content", prompts.dynamicInput(context));
    ObjectNode format = request.putObject("text").putObject("format");
    format.put("type", "json_schema");
    format.put("name", "jpetstore_report_v1");
    format.put("strict", true);
    format.set("schema", schema());
    return request;
  }

  public JsonNode schema() {
    try {
      return mapper.readTree(ReportPromptBuilder.resource("/ai/report-schema.json"));
    } catch (IOException e) {
      throw new IllegalStateException("Invalid bundled report schema", e);
    }
  }
}
