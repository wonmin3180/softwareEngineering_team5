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

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.mybatis.jpetstore.dto.CareMaterial;
import org.mybatis.jpetstore.dto.PreviousTurn;
import org.mybatis.jpetstore.dto.ReportGenerationContext;
import org.mybatis.jpetstore.validator.ReportContextValidator;

/** Fixed instructions and untrusted dynamic data stay in separate API messages. */
public final class ReportPromptBuilder {
  private final ObjectMapper mapper = new ObjectMapper();

  public String fixedInstructions() {
    return resource("/ai/report-instructions.txt");
  }

  public String dynamicInput(ReportGenerationContext context) {
    new ReportContextValidator().validate(context, context == null ? null : context.getExperienceId());
    ObjectNode data = mapper.createObjectNode();
    data.put("animalName", context.getAnimalName());
    data.put("totalDays", context.getTotalDays());
    data.put("monthlyBudget", context.getMonthlyBudget());
    data.put("absenceRange", context.getAbsenceRange());
    data.put("hasExistingPet", context.getHasExistingPet());
    data.put("existingPetType", Boolean.TRUE.equals(context.getHasExistingPet()) ? context.getExistingPetType() : null);
    List<PreviousTurn> turns = new ArrayList<>(context.getTurns());
    turns.sort(Comparator.comparingInt(PreviousTurn::getDayNumber).thenComparingInt(PreviousTurn::getQuestionNumber));
    data.set("turns", mapper.valueToTree(turns));
    ArrayNode materials = data.putArray("careMaterials");
    for (CareMaterial material : context.getCareMaterials()) {
      if (material == null) {
        throw new IllegalArgumentException("Care material must not be null");
      }
      ObjectNode entry = materials.addObject();
      entry.put("materialId", material.getMaterialId());
      entry.put("speciesKey", material.getSpeciesKey());
      entry.put("topic", material.getTopic());
      entry.put("season", material.getSeason());
      entry.put("content", material.getContent());
      entry.put("organization", material.getOrganization());
      entry.put("documentTitle", material.getDocumentTitle());
      entry.put("url", material.getUrl());
      entry.put("checkedAt", material.getCheckedAt() == null ? null : material.getCheckedAt().toString());
    }
    return data.toString();
  }

  static String resource(String path) {
    try (InputStream input = ReportPromptBuilder.class.getResourceAsStream(path)) {
      if (input == null) {
        throw new IllegalStateException("Missing report resource: " + path);
      }
      ByteArrayOutputStream output = new ByteArrayOutputStream();
      byte[] buffer = new byte[4096];
      int count;
      while ((count = input.read(buffer)) != -1) {
        output.write(buffer, 0, count);
      }
      return new String(output.toByteArray(), StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new IllegalStateException("Cannot load report resource: " + path, e);
    }
  }
}
