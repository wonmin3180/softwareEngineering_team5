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

import java.io.IOException;
import java.net.HttpURLConnection;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;

import org.mybatis.jpetstore.dto.GeneratedReport;
import org.mybatis.jpetstore.dto.ReportGenerationContext;
import org.mybatis.jpetstore.support.PetNameText;
import org.mybatis.jpetstore.support.PreparedPoints;
import org.mybatis.jpetstore.validator.AiReportValidator;
import org.mybatis.jpetstore.validator.ReportContextValidator;
import org.springframework.transaction.support.TransactionSynchronizationManager;

public final class OpenAiReportClient implements ReportAiClient {
  static final int MAX_RESPONSE_BYTES = OpenAiResponsesTransport.MAX_RESPONSE_BYTES;

  interface ConnectionFactory {
    HttpURLConnection open() throws IOException;
  }

  private final OpenAiReportConfig config;
  private final OpenAiResponsesTransport transport;
  private final ObjectMapper mapper = new ObjectMapper();

  public OpenAiReportClient(OpenAiReportConfig config) {
    this.config = config;
    transport = new OpenAiResponsesTransport(config);
  }

  OpenAiReportClient(OpenAiReportConfig config, ConnectionFactory connections) {
    this.config = config;
    transport = new OpenAiResponsesTransport(config, connections::open);
  }

  public GeneratedReport generateReport(ReportGenerationContext context) {
    if (!config.isEnabled())
      throw new IllegalStateException("OpenAI report generation is disabled");
    if (TransactionSynchronizationManager.isActualTransactionActive())
      throw new IllegalStateException("OpenAI calls must run outside a transaction");
    Set<Long> ids = new ReportContextValidator().validate(context, context == null ? null : context.getExperienceId());
    JsonNode report = transport.execute(new OpenAiReportRequestBuilder().build(config, context));
    try {
      GeneratedReport result = validate(report, ids);
      PetNameText pet = new PetNameText(context.getPetName(), context.getCategoryId(), context.getHasExistingPet());
      Stream.concat(result.getPreparedPoints().stream(), result.getImprovementPoints().stream()).forEach(finding -> {
        finding.setDescription(pet.render(finding.getDescription()));
        finding.setCheckQuestion(pet.render(finding.getCheckQuestion()));
      });
      if (result.getPreparedPoints().isEmpty()) {
        result
            .setPreparedPoints(PreparedPoints.fromChoices(context.getTurns(), PreparedPoints.isSpecialAnimal(context)));
      }
      return result;
    } catch (IOException | IllegalArgumentException | IllegalStateException error) {
      throw failure(ReportGenerationException.Code.AI_INVALID_RESPONSE);
    }
  }

  private GeneratedReport validate(JsonNode report, Set<Long> ids) throws IOException {
    fields(report, "preparedPoints", "improvementPoints");
    for (String name : Arrays.asList("preparedPoints", "improvementPoints")) {
      JsonNode findings = report.path(name);
      require(findings.isArray());
      for (JsonNode finding : findings) {
        fields(finding, "description", "checkQuestion", "evidenceQuestionIds");
        require(finding.path("description").isTextual());
        JsonNode check = finding.path("checkQuestion");
        require(check.isTextual() || ("preparedPoints".equals(name) && check.isNull()));
        require(finding.path("evidenceQuestionIds").isArray());
        for (JsonNode id : finding.path("evidenceQuestionIds")) {
          require(id.isIntegralNumber() && id.canConvertToLong() && id.longValue() > 0);
        }
      }
    }
    GeneratedReport result = mapper.treeToValue(report, GeneratedReport.class);
    new AiReportValidator().validate(result, ids);
    return result;
  }

  private static void fields(JsonNode node, String... expected) {
    require(node != null && node.isObject());
    Set<String> actual = new HashSet<>();
    node.fieldNames().forEachRemaining(actual::add);
    require(actual.equals(new HashSet<>(Arrays.asList(expected))));
  }

  private static void require(boolean valid) {
    if (!valid) {
      throw new IllegalStateException("Invalid report response");
    }
  }

  private static ReportGenerationException failure(ReportGenerationException.Code code) {
    return new ReportGenerationException(code, "OpenAI report request failed: " + code);
  }
}
