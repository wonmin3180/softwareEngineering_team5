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
<%@ taglib prefix="exp" tagdir="/WEB-INF/tags/experience" %>
<!doctype html>
<html lang="ko">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>리포트 보관함 · JPetStore</title>
    <link rel="stylesheet" href="<c:url value='/css/experience-play.css'/>">
</head>
<body>
<main class="play">
    <nav class="topbar" aria-label="체험 메뉴">
        <a href="<c:url value='/catalog'/>">← JPetStore</a>
        <span>나랑 살아볼래?</span>
    </nav>
    <h1 class="entry-title">리포트 보관함</h1>
    <c:if test="${not empty selectedAnimal}">
        <section class="entry-shelf" aria-labelledby="selected-animal">
            <h2 id="selected-animal"><c:out value="${selectedAnimal.label}"/> 체험</h2>
            <exp:entry label="${selectedCompleted ? '완료 리포트 보기' : '나랑 살아볼래?'}"
                       startUrl="${selectedCompleted ? selectedReportUrl : selectedSetupUrl}"
                       resumeUrl="${empty selectedProgress ? '' : selectedResumeUrl}"
                       petName="${petNames[selectedAnimal.itemId]}" progress="${selectedProgress}" />
        </section>
    </c:if>
    <section class="entry-shelf" aria-labelledby="in-progress">
        <h2 id="in-progress">진행 중인 체험</h2>
        <c:if test="${empty progressByItem}"><p>아직 진행 중인 체험이 없어요.</p></c:if>
        <c:forEach items="${animals}" var="pet">
            <c:if test="${not empty progressByItem[pet.itemId]}">
                <c:url var="resumeUrl" value="/experience/preview.jsp"><c:param name="itemId" value="${pet.itemId}"/></c:url>
                <div class="entry-row">
                    <span><strong><c:out value="${empty petNames[pet.itemId] ? pet.label : petNames[pet.itemId]}"/></strong> · <c:out value="${progressByItem[pet.itemId]}"/></span>
                    <a href="<c:out value='${resumeUrl}'/>">이어서 하기</a>
                </div>
            </c:if>
        </c:forEach>
    </section>
    <section class="entry-shelf" aria-labelledby="reports">
        <h2 id="reports">완료 리포트</h2>
        <c:forEach items="${completedAnimals}" var="pet">
            <c:url var="reportUrl" value="/experience/report.jsp"><c:param name="itemId" value="${pet.itemId}"/></c:url>
            <div class="entry-row"><span><strong><c:out value="${empty petNames[pet.itemId] ? pet.label : petNames[pet.itemId]}"/></strong> · <c:out value="${pet.label}"/> · 체험 완료</span><a href="<c:out value='${reportUrl}'/>">리포트 보기</a></div>
        </c:forEach>
        <c:if test="${empty completedAnimals}">
            <p>생성된 리포트가 없어요. 지금 체험해볼까요?</p>
            <a class="experience-entry-button" href="<c:url value='/catalog'/>">체험하러 가기</a>
        </c:if>
    </section>
</main>
</body>
</html>
