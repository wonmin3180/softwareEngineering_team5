<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!doctype html><html lang="ko"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>체험 설정 · JPetStore</title>
<link rel="stylesheet" href="<c:url value='/css/experience-play.css'/>">
</head><body><main class="play">
<nav class="topbar"><a href="<c:url value='/catalog'/>">← JPetStore</a><span>나랑 살아볼래?</span></nav>
<h1>함께 살기 전, 체험을 준비해요</h1>
<p><c:out value="${product.name}"/>와 3일간 시작하고, 마지막 날 7일까지 연장할 수 있어요.</p>
<c:if test="${not empty errorMessage}"><p role="alert"><c:out value="${errorMessage}"/></p></c:if>
<form method="post" action="<c:out value='${startUrl}'/>" class="question">
<input type="hidden" name="itemId" value="<c:out value='${itemId}'/>">
<p><label>동물 이름 <input name="petName" maxlength="50" required value="<c:out value='${petName}'/>"></label></p>
<p><label>월 돌봄 예산(원) <input type="number" name="monthlyBudget" min="0" max="2147483647" required value="<c:out value='${monthlyBudget}'/>"></label></p>
<p><label>하루 외출 시간 <input type="number" name="absenceRange" min="0" max="24" step="any" required value="<c:out value='${absenceRange}'/>"></label></p>
<fieldset><legend>현재 반려동물이 있나요?</legend>
<label><input type="radio" name="hasExistingPet" value="false" required <c:if test="${hasExistingPet ne true}">checked</c:if>>없어요</label>
<label><input type="radio" name="hasExistingPet" value="true" <c:if test="${hasExistingPet eq true}">checked</c:if>>있어요</label>
<p><label>있다면 종류 <input name="existingPetType" maxlength="100" value="<c:out value='${existingPetType}'/>"></label></p>
</fieldset><button type="submit">3일 체험 시작</button>
</form></main></body></html>
