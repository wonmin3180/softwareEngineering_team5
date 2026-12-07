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

import org.mybatis.jpetstore.support.ExperienceDay;

public class QuestionGenerationRequest {

  private Long experienceId;
  private String itemId;
  private String productId;

  private int totalDays;
  private int dayNumber;
  private int questionNumber;

  private Integer monthlyBudget;
  private String absenceRange;
  private Boolean hasExistingPet;
  private String existingPetType;
  private String petName;
  private String animalName;
  private String categoryId;

  private List<CareMaterial> careMaterials = new ArrayList<>();

  public List<CareMaterial> getCareMaterials() {
    return careMaterials;
  }

  public void setCareMaterials(List<CareMaterial> values) {
    careMaterials = new ArrayList<>(values);
  }

  private List<PreviousTurn> previousTurns = new ArrayList<>();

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

  public String getProductId() {
    return productId;
  }

  public void setProductId(String productId) {
    this.productId = productId;
  }

  public String getSeason() {
    return ExperienceDay.season(dayNumber);
  }

  public String getSceneCue() {
    return ExperienceDay.sceneCue(experienceId, itemId, dayNumber);
  }

  public int getTotalDays() {
    return totalDays;
  }

  public void setTotalDays(int totalDays) {
    this.totalDays = totalDays;
  }

  public int getDayNumber() {
    return dayNumber;
  }

  public void setDayNumber(int dayNumber) {
    this.dayNumber = dayNumber;
  }

  public int getQuestionNumber() {
    return questionNumber;
  }

  public void setQuestionNumber(int questionNumber) {
    this.questionNumber = questionNumber;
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

  public String getPetName() {
    return petName;
  }

  public void setPetName(String petName) {
    this.petName = petName;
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

  public List<PreviousTurn> getPreviousTurns() {
    return previousTurns;
  }

  public void setPreviousTurns(List<PreviousTurn> previousTurns) {
    this.previousTurns = previousTurns == null ? new ArrayList<>() : new ArrayList<>(previousTurns);
  }
}
