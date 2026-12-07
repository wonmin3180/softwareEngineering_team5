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
package org.mybatis.jpetstore.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.InputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.mybatis.jpetstore.dto.CareMaterial;
import org.mybatis.jpetstore.support.ExperienceDay;

/** Reviewed, versioned local summaries. Does not fetch arbitrary URLs at runtime. */
public final class CareMaterialCatalog {
  // Cache only the read-only source. Each request receives its own mutable DTOs.
  private static final JsonNode ROWS = load();

  private static JsonNode load() {
    try (InputStream input = CareMaterialCatalog.class.getResourceAsStream("/ai/care-materials.json")) {
      if (input == null)
        throw new IllegalStateException("Missing care material catalog");
      return new ObjectMapper().readTree(input);
    } catch (java.io.IOException e) {
      throw new IllegalStateException("Cannot load care materials", e);
    }
  }

  public boolean hasFourSeasons(String productId, String category) {
    Set<String> available = forProduct(productId, category).stream().map(CareMaterial::getSeason)
        .collect(Collectors.toSet());
    for (int day = 4; day <= 7; day++) {
      if (!available.contains(ExperienceDay.season(day)))
        return false;
    }
    return true;
  }

  public List<CareMaterial> forDay(String productId, String category, int day) {
    String season = ExperienceDay.season(day);
    List<CareMaterial> materials = forProduct(productId, category);
    materials.removeIf(row -> !"GENERAL".equals(row.getSeason()) && !season.equals(row.getSeason()));
    return materials;
  }

  public List<CareMaterial> forProduct(String productId, String category) {
    List<CareMaterial> result = new ArrayList<>();
    for (JsonNode row : ROWS) {
      String species = row.path("speciesKey").asText();
      if (!species.equals(productId) && !species.equals(category))
        continue;
      CareMaterial m = new CareMaterial();
      m.setMaterialId(row.path("materialId").asText());
      m.setSpeciesKey(species);
      m.setTopic(row.path("topic").asText());
      m.setSeason(row.path("season").asText());
      m.setContent(row.path("content").asText());
      m.setOrganization(row.path("organization").asText());
      m.setDocumentTitle(row.path("documentTitle").asText());
      m.setUrl(row.path("url").asText());
      m.setCheckedAt(LocalDate.parse(row.path("checkedAt").asText()));
      result.add(m);
    }
    return result;
  }
}
