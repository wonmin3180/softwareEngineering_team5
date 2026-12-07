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

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashSet;

import org.mybatis.jpetstore.dto.GeneratedQuestion;
import org.mybatis.jpetstore.dto.QuestionGenerationRequest;
import org.mybatis.jpetstore.support.PetNameText;
import org.mybatis.jpetstore.validator.AiQuestionValidator;

public final class OpenAiQuestionClient implements AiClient {
  private final OpenAiReportConfig config;
  private final OpenAiResponsesTransport transport;
  private final ObjectMapper mapper = new ObjectMapper();

  public OpenAiQuestionClient(OpenAiReportConfig config) {
    this(config, new OpenAiResponsesTransport(config));
  }

  OpenAiQuestionClient(OpenAiReportConfig config, OpenAiResponsesTransport transport) {
    this.config = config;
    this.transport = transport;
    SimpleModule dates = new SimpleModule();
    dates.addSerializer(LocalDate.class, new JsonSerializer<LocalDate>() {
      public void serialize(LocalDate value, JsonGenerator gen, SerializerProvider provider) throws IOException {
        gen.writeString(value.toString());
      }
    });
    mapper.registerModule(dates);
  }

  public GeneratedQuestion generateQuestion(QuestionGenerationRequest input) {
    if (!config.isEnabled())
      throw new IllegalStateException("OpenAI is disabled");
    if (input == null || input.getCareMaterials().isEmpty())
      throw new IllegalArgumentException("검증된 돌봄 자료가 없습니다.");
    try {
      ObjectNode data = mapper.valueToTree(input);
      data.remove(Arrays.asList("experienceId", "itemId", "petName"));
      // Only a first question needs a new backdrop. Mark the exact pair to continue in the existing history.
      if (input.getQuestionNumber() > 1)
        data.remove("sceneCue");
      PetNameText pet = new PetNameText(input.getPetName(), input.getCategoryId(), input.getHasExistingPet());
      // Earlier questions can include legacy introductions. Keep answers verbatim.
      for (JsonNode turn : data.path("previousTurns")) {
        if (input.getQuestionNumber() > 1 && turn.path("dayNumber").asInt() == input.getDayNumber()
            && turn.path("questionNumber").asInt() == input.getQuestionNumber() - 1) {
          ((ObjectNode) turn).put("immediate", true);
        }
        if (turn.path("questionText").isTextual()) {
          ((ObjectNode) turn).put("questionText", pet.question(turn.get("questionText").textValue()));
        }
      }
      ObjectNode request = mapper.createObjectNode();
      request.put("model", config.getModel()).put("store", false).put("max_output_tokens", config.getMaxOutputTokens());
      if (!config.getReasoningEffort().isEmpty())
        request.putObject("reasoning").put("effort", config.getReasoningEffort());
      request.putArray("input").addObject().put("role", "system").put("content",
          ReportPromptBuilder.resource("/ai/question-instructions.txt"));
      ((com.fasterxml.jackson.databind.node.ArrayNode) request.get("input")).addObject().put("role", "user")
          .put("content", data.toString());
      ObjectNode format = request.putObject("text").putObject("format");
      format.put("name", "jpetstore_question_v1").put("type", "json_schema").put("strict", true);
      // Bind the contract to the current day's question, rather than letting the
      // model interpret "first question" as the first question of the whole journey.
      ObjectNode schema = (ObjectNode) mapper.readTree(ReportPromptBuilder.resource("/ai/question-schema.json"));
      boolean choice = input.getQuestionNumber() == 1;
      ObjectNode properties = (ObjectNode) schema.get("properties");
      ((ObjectNode) properties.get("answerType")).putArray("enum").add(choice ? "choice" : "text");
      ((ObjectNode) properties.get("options")).put("minItems", choice ? 3 : 0).put("maxItems", choice ? 3 : 0);
      format.set("schema", schema);
      JsonNode result = transport.execute(request);
      HashSet<String> fields = new HashSet<>();
      if (result == null || !result.isObject())
        throw new IllegalStateException();
      result.fieldNames().forEachRemaining(fields::add);
      if (!fields.equals(new HashSet<>(Arrays.asList("questionText", "answerType", "options")))
          || !result.path("questionText").isTextual() || !result.path("answerType").isTextual()
          || !result.path("options").isArray())
        throw new IllegalStateException();
      for (JsonNode option : result.path("options")) {
        if (!option.isTextual() || option.textValue().length() > 2000)
          throw new IllegalStateException();
      }
      GeneratedQuestion question = mapper.treeToValue(result, GeneratedQuestion.class);
      if (question.getQuestionText().trim().isEmpty() || question.getQuestionText().length() > 2000)
        throw new IllegalStateException();
      question.setQuestionText(pet.question(question.getQuestionText()));
      question.getOptions().replaceAll(pet::choice);
      new AiQuestionValidator().validate(question);
      if (question.getQuestionText().length() > 2000
          || question.getOptions().stream().anyMatch(option -> option.length() > 2000)
          || (input.getQuestionNumber() == 1
              && (!"choice".equals(question.getAnswerType()) || question.getOptions().size() != 3))
          || (input.getQuestionNumber() != 1 && !"text".equals(question.getAnswerType())))
        throw new IllegalStateException();
      return question;
    } catch (ReportGenerationException error) {
      throw error;
    } catch (IOException | IllegalStateException error) {
      throw new ReportGenerationException(ReportGenerationException.Code.AI_INVALID_RESPONSE, "질문 응답 형식 오류");
    }
  }
}
