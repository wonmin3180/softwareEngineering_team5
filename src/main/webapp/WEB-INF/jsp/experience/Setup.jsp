<%--

       Copyright 2010-2026 the original author or authors.

       Licensed under the Apache License, Version 2.0 (the "License");
       you may not use this file except in compliance with the License.
       You may obtain a copy of the License at

          https://www.apache.org/licenses/LICENSE-2.0

       Unless required by applicable law or agreed to in writing, software
       distributed under the License is distributed on an "AS IS" BASIS,
       WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
       See the License for the specific language governing permissions and
       limitations under the License.

--%>
<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!doctype html>
<html lang="ko"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>체험 설정 · JPetStore</title><link rel="stylesheet" href="<c:url value='/css/jpetstore.css'/>"><link rel="stylesheet" href="<c:url value='/css/experience-play.css'/>"><link rel="stylesheet" href="<c:url value='/css/experience-entry.css'/>"></head>
<body><main class="play setup-page">
    <nav class="topbar"><a href="<c:url value='/catalog'/>">← JPetStore</a><span>나랑 살아볼래?</span></nav>
    <section class="setup-card">
        <p class="progress">체험 시작 전</p>
        <h1><c:out value="${animal.label}"/>와의 생활을 준비해요</h1>
        <div class="setup-animal">
            <img class="entry-pet" src="<c:url value='/images/experience/${animal.sprite}.png'/>" alt="${animal.label}">
            <div><p><strong><c:out value="${animal.description}"/></strong></p>
                <p>상품 항목: <c:out value="${animal.itemId}"/> · <c:choose><c:when test="${animal.stock == 0}">품절 · 체험 가능</c:when><c:otherwise>재고 <c:out value="${animal.stock}"/>개</c:otherwise></c:choose></p>
                <p class="setup-note">재고는 표시 정보이며 체험으로 상품을 예약하거나 차감하지 않습니다.</p></div>
        </div>
        <c:if test="${not empty setupError}"><p class="error" role="alert"><c:out value="${setupError}"/></p></c:if>
        <c:url var="defaultStartUrl" value="/experience/start"/>
        <form method="post" action="<c:out value='${empty startUrl ? defaultStartUrl : startUrl}'/>">
            <input type="hidden" name="itemId" value="<c:out value='${animal.itemId}'/>">
            <label for="petName">함께할 동물 이름</label>
            <div><input id="petName" name="petName" maxlength="20" required value="<c:out value='${param.petName}'/>" placeholder="직접 이름을 지어 주세요"><c:if test="${not empty nameError}"><span class="error"><c:out value="${nameError}"/></span></c:if></div>
            <label for="monthlyBudget">월 돌봄 예산 (원)</label>
            <div><input id="monthlyBudget" name="monthlyBudget" type="number" min="1" max="100000000" required value="<c:out value='${param.monthlyBudget}'/>" placeholder="예: 100000"><c:if test="${not empty budgetError}"><span class="error"><c:out value="${budgetError}"/></span></c:if></div>
            <label for="absenceRange">하루 평균 외출 시간</label>
            <div><select id="absenceRange" name="absenceRange" required><option value="under2" ${param.absenceRange == 'under2' ? 'selected' : ''}>2시간 미만</option><option value="2to5" ${param.absenceRange == '2to5' ? 'selected' : ''}>2~5시간</option><option value="over5" ${param.absenceRange == 'over5' ? 'selected' : ''}>5시간 이상</option></select><c:if test="${not empty outingError}"><span class="error"><c:out value="${outingError}"/></span></c:if></div>
            <fieldset><legend>기존 반려동물이 있나요?</legend>
                <label><input type="radio" name="hasExistingPet" value="true" ${param.hasExistingPet == 'true' ? 'checked' : ''}> 있어요</label>
                <label><input type="radio" name="hasExistingPet" value="false" ${param.hasExistingPet != 'true' ? 'checked' : ''}> 없어요</label>
            </fieldset>
            <label for="existingPetType">기존 반려동물 종류</label>
            <div><input id="existingPetType" name="existingPetType" value="<c:out value='${param.existingPetType}'/>" placeholder="예: 고양이" ${param.hasExistingPet == 'true' ? 'required' : 'disabled'}><c:if test="${not empty existingPetError}"><span class="error"><c:out value="${existingPetError}"/></span></c:if></div>
            <fieldset><legend>체험 기간</legend>
                <label><input type="radio" name="totalDays" value="3" ${param.totalDays != '7' ? 'checked' : ''}> 기본 3일 · 12문항</label>
                <c:choose><c:when test="${animal.seasonalCareAvailable}"><label><input type="radio" name="totalDays" value="7" ${param.totalDays == '7' ? 'checked' : ''}> 사계절 7일 · 28문항</label></c:when><c:otherwise><span>사계절 체험 자료가 없어 기본 3일만 선택할 수 있어요.</span></c:otherwise></c:choose>
            </fieldset>
            <c:if test="${not empty durationError}"><p class="error"><c:out value="${durationError}"/></p></c:if>
            <button type="submit">설정 저장하고 시작하기</button>
        </form>
    </section>
</main><script>document.querySelectorAll('input[name="hasExistingPet"]').forEach(function (input) { input.addEventListener('change', function () { var type = document.getElementById('existingPetType'); type.disabled = this.value !== 'true'; type.required = this.value === 'true'; }); });</script></body></html>
