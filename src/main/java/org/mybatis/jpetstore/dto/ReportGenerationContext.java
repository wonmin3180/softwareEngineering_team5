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
package org.mybatis.jpetstore.dto;

import java.util.ArrayList;
import java.util.List;

/** Server-loaded snapshot for report generation; never bind directly to a public request. */
public class ReportGenerationContext {
  private Long experienceId;
  private String itemId;
  private String animalName;
  private String categoryId;
  private String petName;
  private int totalDays;
  private Integer monthlyBudget;
  private String absenceRange;
  private Boolean hasExistingPet;
  private String existingPetType;
  private List<PreviousTurn> turns = new ArrayList<>();
  private List<CareMaterial> careMaterials = new ArrayList<>();

  public Long getExperienceId() {
    return experienceId;
  }

  public void setExperienceId(Long experienceId) {
    this.experienceId = experienceId;
  }

  public String getItemId() {
    return itemId;
  }

  public void setItemId(String itemId) {
    this.itemId = itemId;
  }

  public String getAnimalName() {
    return animalName;
  }

  public void setAnimalName(String animalName) {
    this.animalName = animalName;
  }

  public String getCategoryId() {
    return categoryId;
  }

  public void setCategoryId(String categoryId) {
    this.categoryId = categoryId;
  }

  public String getPetName() {
    return petName;
  }

  public void setPetName(String petName) {
    this.petName = petName;
  }

  public int getTotalDays() {
    return totalDays;
  }

  public void setTotalDays(int totalDays) {
    this.totalDays = totalDays;
  }

  public Integer getMonthlyBudget() {
    return monthlyBudget;
  }

  public void setMonthlyBudget(Integer monthlyBudget) {
    this.monthlyBudget = monthlyBudget;
  }

  public String getAbsenceRange() {
    return absenceRange;
  }

  public void setAbsenceRange(String absenceRange) {
    this.absenceRange = absenceRange;
  }

  public Boolean getHasExistingPet() {
    return hasExistingPet;
  }

  public void setHasExistingPet(Boolean hasExistingPet) {
    this.hasExistingPet = hasExistingPet;
  }

  public String getExistingPetType() {
    return existingPetType;
  }

  public void setExistingPetType(String existingPetType) {
    this.existingPetType = existingPetType;
  }

  public List<PreviousTurn> getTurns() {
    return turns;
  }

  public void setTurns(List<PreviousTurn> turns) {
    this.turns = turns == null ? new ArrayList<>() : new ArrayList<>(turns);
  }

  public List<CareMaterial> getCareMaterials() {
    return careMaterials;
  }

  public void setCareMaterials(List<CareMaterial> careMaterials) {
    this.careMaterials = careMaterials == null ? new ArrayList<>() : new ArrayList<>(careMaterials);
  }
}
