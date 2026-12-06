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
    <c:set var="setupItemId" value="${not empty itemId ? itemId : (not empty item.itemId ? item.itemId : animal.itemId)}"/>
    <c:set var="setupName" value="${not empty product.name ? product.name : (not empty item.product.name ? item.product.name : animal.label)}"/>
    <c:set var="setupDescription" value="${not empty product.description ? product.description : (not empty item.product.description ? item.product.description : animal.description)}"/>
    <c:set var="setupStock" value="${not empty item ? item.quantity : animal.stock}"/>
    <c:set var="setupCategory" value="${not empty product.categoryId ? product.categoryId : item.product.categoryId}"/>
    <c:choose>
        <c:when test="${setupCategory eq 'CATS'}"><c:set var="setupSprite" value="ginger-cat"/></c:when>
        <c:when test="${setupCategory eq 'DOGS'}"><c:set var="setupSprite" value="retriever"/></c:when>
        <c:when test="${setupCategory eq 'FISH'}"><c:set var="setupSprite" value="goldfish"/></c:when>
        <c:when test="${setupCategory eq 'BIRDS'}"><c:set var="setupSprite" value="parrot"/></c:when>
        <c:when test="${setupCategory eq 'REPTILES'}"><c:set var="setupSprite" value="iguana"/></c:when>
        <c:otherwise><c:set var="setupSprite" value="${not empty animal.sprite ? animal.sprite : 'paw'}"/></c:otherwise>
    </c:choose>
    <section class="setup-card">
        <p class="progress">체험 시작 전</p>
        <h1><c:out value="${setupName}"/>와의 생활을 준비해요</h1>
        <div class="setup-animal">
            <img class="entry-pet" src="<c:url value='/images/experience/${setupSprite}.png'/>" alt="<c:out value='${setupName}'/>">
            <div><p><strong><c:out value="${setupDescription}"/></strong></p>
                <p>상품 항목: <c:out value="${setupItemId}"/> · <c:choose><c:when test="${setupStock <= 0}">품절 · 체험 가능</c:when><c:otherwise>재고 <c:out value="${setupStock}"/>개</c:otherwise></c:choose></p>
                </div>
        </div>
        <c:if test="${not empty setupError or not empty errorMessage}"><p class="error" role="alert"><c:out value="${not empty setupError ? setupError : errorMessage}"/></p></c:if>
        <c:url var="defaultStartUrl" value="/experience/start"/>
        <form method="post" action="<c:out value='${empty startUrl ? defaultStartUrl : startUrl}'/>">
            <input type="hidden" name="itemId" value="<c:out value='${setupItemId}'/>">
            <label for="petName">함께할 동물 이름</label>
            <div><input id="petName" name="petName" maxlength="50" required value="<c:out value='${not empty petName ? petName : param.petName}'/>" placeholder="직접 이름을 지어 주세요"><c:if test="${not empty nameError or not empty errors.petName}"><span class="error"><c:out value="${not empty nameError ? nameError : errors.petName}"/></span></c:if></div>
            <label for="monthlyBudget">월 돌봄 예산 (원)</label>
            <div><input id="monthlyBudget" name="monthlyBudget" type="number" min="0" max="100000000" step="1" required value="<c:out value='${not empty monthlyBudget ? monthlyBudget : param.monthlyBudget}'/>" placeholder="예: 100000"><c:if test="${not empty budgetError or not empty errors.monthlyBudget}"><span class="error"><c:out value="${not empty budgetError ? budgetError : errors.monthlyBudget}"/></span></c:if></div>
            <label for="absenceRange">하루 평균 외출 시간 (시간)</label>
            <div><input id="absenceRange"
                        name="absenceRange"
                        type="number"
                        min="0"
                        max="24"
                        step="any"
                        required
                        value="<c:out value='${not empty absenceRange ? absenceRange : param.absenceRange}'/>"
                        placeholder="예: 8 또는 8.5">

                <c:if test="${not empty outingError or not empty errors.absenceRange}">
    <span class="error">
        <c:out value="${not empty outingError ? outingError : errors.absenceRange}"/>
    </span>
                </c:if></div>
            <fieldset><legend>기존 반려동물이 있나요?</legend>
                <label><input type="radio" name="hasExistingPet" value="true" ${(hasExistingPet == true or param.hasExistingPet == 'true') ? 'checked' : ''}> 있어요</label>
                <label><input type="radio" name="hasExistingPet" value="false" ${(hasExistingPet != true and param.hasExistingPet != 'true') ? 'checked' : ''}> 없어요</label>
            </fieldset>
            <label for="existingPetType">기존 반려동물 종류</label>
            <div><input id="existingPetType" name="existingPetType" maxlength="50" value="<c:out value='${not empty existingPetType ? existingPetType : param.existingPetType}'/>" placeholder="예: 고양이" ${(hasExistingPet == true or param.hasExistingPet == 'true') ? 'required' : 'disabled'}><c:if test="${not empty existingPetError or not empty errors.existingPetType}"><span class="error"><c:out value="${not empty existingPetError ? existingPetError : errors.existingPetType}"/></span></c:if></div>
            <button type="submit">설정 저장하고 시작하기</button>
        </form>
    </section>
</main><script>
var setupForm = document.querySelector('.setup-card form');
document.querySelectorAll('input[name="hasExistingPet"]').forEach(function (input) {
    input.addEventListener('change', function () {
        var type = document.getElementById('existingPetType');
        type.disabled = this.value !== 'true';
        type.required = this.value === 'true';
        if (type.disabled) type.value = '';
    });
});
/* The temporary JSP preview used old range strings. Keep the visible/API field numeric,
   and adapt only when posting to that preview; the real /experience/start receives the number. */
setupForm.addEventListener('submit', function () {
    if (!/\/experience\/setup\.jsp(?:\?|$)/.test(setupForm.action)) return;
    var absence = document.getElementById('absenceRange');
    var hours = Number(absence.value);
    absence.type = 'hidden';
    absence.value = hours < 2 ? 'under2' : (hours <= 5 ? '2to5' : 'over5');
});
</script></body></html>
