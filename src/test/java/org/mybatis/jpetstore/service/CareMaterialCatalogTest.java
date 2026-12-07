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

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.InputStream;
import java.net.URI;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mybatis.jpetstore.domain.Product;
import org.mybatis.jpetstore.dto.CareMaterial;
import org.mybatis.jpetstore.mapper.MapperTestContext;
import org.mybatis.jpetstore.mapper.ProductMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = MapperTestContext.class)
class CareMaterialCatalogTest {
  private static final String[] DAY_SEASONS = { "GENERAL", "GENERAL", "GENERAL", "SPRING", "SUMMER", "AUTUMN",
      "WINTER" };
  private final CareMaterialCatalog catalog = new CareMaterialCatalog();

  @Autowired
  private ProductMapper products;

  @Test
  void everyProductHasItsOwnBasicsAndAllFourSeasons() {
    List<Product> animals = products.searchProductList("%");
    assertThat(animals).hasSize(16);
    for (Product animal : animals) {
      String id = animal.getProductId();
      String category = animal.getCategoryId();
      assertThat(catalog.hasFourSeasons(id, category)).as(id).isTrue();
      List<CareMaterial> materials = catalog.forProduct(id, category);
      assertThat(materials).as(id).anyMatch(m -> id.equals(m.getSpeciesKey()) && "GENERAL".equals(m.getSeason()));
      assertThat(materials).as(id).allSatisfy(m -> assertThat(m.getSpeciesKey()).isIn(id, category));
      assertThat(materials).extracting(CareMaterial::getSeason).as(id).containsOnly("GENERAL", "SPRING", "SUMMER",
          "AUTUMN", "WINTER");
      for (int day = 1; day <= DAY_SEASONS.length; day++) {
        String season = DAY_SEASONS[day - 1];
        List<String> expected = materials.stream()
            .filter(m -> "GENERAL".equals(m.getSeason()) || season.equals(m.getSeason()))
            .map(CareMaterial::getMaterialId).collect(Collectors.toList());
        List<CareMaterial> actual = catalog.forDay(id, category, day);
        assertThat(actual).as("%s day %d", id, day).extracting(CareMaterial::getMaterialId)
            .containsExactlyInAnyOrderElementsOf(expected);
      }
    }
    assertThat(catalog.forProduct("unknown", "unknown")).isEmpty();
    assertThat(catalog.hasFourSeasons("unknown", "unknown")).isFalse();
    assertThat(catalog.forProduct("FI-FW-01", "FISH")).allMatch(m -> "FI-FW-01".equals(m.getSpeciesKey()));
  }

  @Test
  void everySourceIsTraceableUniqueAndUsedByTheCatalog() throws Exception {
    Set<String> used = new HashSet<>();
    for (Product animal : products.searchProductList("%")) {
      for (CareMaterial material : catalog.forProduct(animal.getProductId(), animal.getCategoryId())) {
        String id = material.getMaterialId();
        assertThat(id).isNotBlank();
        assertThat(material.getTopic()).as(id).isNotBlank();
        assertThat(material.getContent()).as(id).isNotBlank();
        assertThat(material.getOrganization()).as(id).isNotBlank();
        assertThat(material.getDocumentTitle()).as(id).isNotBlank();
        assertThat(material.getCheckedAt()).as(id).isNotNull();
        URI url = URI.create(material.getUrl());
        assertThat(url.getScheme()).as(id).isEqualTo("https");
        assertThat(url.getHost()).as(id).isNotBlank();
        used.add(id);
      }
    }
    // Category-wide material is shared. Each ID must still occur exactly once in the resource.
    try (InputStream input = getClass().getResourceAsStream("/ai/care-materials.json")) {
      JsonNode rows = new ObjectMapper().readTree(input);
      Set<String> ids = new HashSet<>();
      for (JsonNode row : rows) {
        String id = row.path("materialId").asText();
        assertThat(ids.add(id)).as("Duplicate material ID %s", id).isTrue();
      }
      assertThat(used).containsExactlyInAnyOrderElementsOf(ids);
    }
  }
}
