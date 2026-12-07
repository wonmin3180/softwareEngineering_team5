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

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.mybatis.jpetstore.dto.CareMaterial;

class CareMaterialCatalogTest {
  @Test
  void reviewedMaterialsCoverSupportedCatalogProductsOnly() {
    CareMaterialCatalog catalog = new CareMaterialCatalog();
    String[][] products = { { "K9-BD-01", "DOGS" }, { "K9-PO-02", "DOGS" }, { "K9-DL-01", "DOGS" },
        { "K9-RT-01", "DOGS" }, { "K9-RT-02", "DOGS" }, { "K9-CW-01", "DOGS" }, { "FL-DSH-01", "CATS" },
        { "FL-DLH-02", "CATS" }, { "FI-FW-01", "FISH" }, { "FI-FW-02", "FISH" }, { "AV-CB-01", "BIRDS" },
        { "AV-SB-02", "BIRDS" }, { "RP-LI-02", "REPTILES" } };
    for (String[] product : products) {
      List<CareMaterial> rows = catalog.forProduct(product[0], product[1]);
      assertFalse(rows.isEmpty(), product[0]);
      for (CareMaterial row : rows) {
        assertTrue(row.getSpeciesKey().equals(product[0]) || row.getSpeciesKey().equals(product[1]));
        assertTrue(row.getUrl().startsWith("https://"));
        assertNotNull(row.getCheckedAt());
        assertFalse(row.getContent().isEmpty());
      }
    }
    assertTrue(catalog.forProduct("FI-SW-01", "FISH").isEmpty());
    assertTrue(catalog.forProduct("FI-SW-02", "FISH").isEmpty());
    assertTrue(catalog.forProduct("RP-SN-01", "REPTILES").isEmpty());
    assertTrue(catalog.forProduct("unknown", "unknown").isEmpty());
    assertTrue(catalog.forProduct("FI-FW-01", "FISH").stream().allMatch(row -> row.getSpeciesKey().equals("FI-FW-01")));
  }
}
