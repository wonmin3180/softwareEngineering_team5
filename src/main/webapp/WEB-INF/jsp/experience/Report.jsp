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
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<!doctype html>
<html lang="ko"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>체험 리포트 · JPetStore</title><link rel="stylesheet" href="<c:url value='/css/experience-play.css'/>"><link rel="stylesheet" href="<c:url value='/css/experience-entry.css'/>"></head>
<body><main class="play report-page">
    <nav class="topbar"><a href="<c:url value='/reports'/>">← 리포트 보관함</a><span>체험 결과</span></nav>
    <section class="report-card">
        <p class="progress">체험 완료 · 리포트 #<c:out value="${reportId}"/></p>
        <h1><c:out value="${withPetName}"/> 함께한 <c:out value="${duration}"/>일 체험</h1>
        <p>총 <strong><c:out value="${answerCount}"/>개</strong>의 체험 답변을 바탕으로 체험 속 선택을 돌아보세요.</p>
        <div class="report-animal"><img class="entry-pet" src="<c:url value='/images/experience/${animal.sprite}.png'/>" alt=""><span><c:out value="${animal.label}"/> · <c:out value="${animal.itemId}"/></span></div>
        <p>설정한 월 예산: <strong><fmt:formatNumber value="${setup.monthlyBudget}" pattern="#,##0"/>원</strong> · 외출 시간: <c:out value="${setup.absenceRange}"/></p>
        <c:if test="${setup.hasExistingPet}"><p>기존 반려동물: <c:out value="${setup.existingPetType}"/></p></c:if>
        <h2>체험 진행도</h2>
        <div class="report-chart" role="img" aria-label="${duration}일 체험을 모두 완료했습니다.">
            <c:forEach begin="1" end="${duration}" var="day"><div class="report-day"><span>${day}일차</span><span class="report-bar"><span></span></span><strong>4/4</strong></div></c:forEach>
        </div>
        <h2>체험에서 생각해 본 대응</h2>
        <c:choose>
            <c:when test="${empty preparedPoints}">
                <p class="setup-note">저장된 답변만으로는 구체적인 대응을 확인하기 어려워요. 아래에서 질문과 답변을 다시 살펴보세요.</p>
            </c:when>
            <c:otherwise>
                <ul class="report-checklist prepared-points">
                    <c:forEach items="${preparedPoints}" var="point">
                        <li>
                            <strong><c:out value="${point.description}"/></strong>
                            <blockquote class="report-evidence" aria-label="근거가 된 문답">
                                <c:forEach items="${point.evidence}" var="turn">
                                    <%@ include file="Turn.jspf" %>
                                </c:forEach>
                            </blockquote>
                        </li>
                    </c:forEach>
                </ul>
            </c:otherwise>
        </c:choose>
        <h2>더 확인할 질문</h2>
        <ul class="report-checklist follow-ups">
            <c:forEach items="${followUps}" var="followUp">
                <li>
                    <p><c:out value="${followUp.description}"/></p>
                    <label>
                        <input type="checkbox">
                        <c:out value="${followUp.question}"/>
                    </label>
                    <blockquote class="report-evidence" aria-label="근거가 된 문답">
                        <c:forEach items="${followUp.evidence}" var="turn">
                            <%@ include file="Turn.jspf" %>
                        </c:forEach>
                    </blockquote>
                </li>
            </c:forEach>
        </ul>
        <h2>체험 질문과 답변 (<c:out value="${answerCount}"/>개)</h2>
        <ol class="answer-list">
            <c:forEach items="${answers}" var="turn">
                <li><%@ include file="Turn.jspf" %></li>
            </c:forEach>
        </ol>
        <p class="setup-note">저장된 가상 체험의 답변을 정리한 리포트입니다. 실제 행동 완료, 사육 가능 여부나 입양 적합성을 판정하지 않습니다.</p>
        <a class="experience-entry-button" href="<c:url value='/reports'/>">
            보관함으로
        </a>
    </section>
</main></body></html>
