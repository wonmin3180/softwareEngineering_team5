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
    <title>체험 미리보기 · JPetStore</title>
    <link rel="stylesheet" href="<c:url value='/css/experience-play.css'/>">
</head>
<body>
<main class="play">
    <nav class="topbar" aria-label="체험 메뉴">
        <a href="<c:url value='/catalog'/>">← JPetStore</a>
        <span>나랑 살아볼래?</span>
    </nav>
    <h1 class="entry-title">체험 미리보기</h1>
    <div class="animal-list">
        <c:forEach items="${animals}" var="pet">
            <c:url var="playUrl" value="/experience/preview.jsp"><c:param name="itemId" value="${pet.itemId}"/></c:url>
            <c:set var="position" value="${progressByItem[pet.itemId]}"/>
            <section class="entry-card">
                <img class="entry-pet" alt="" src="<c:url value='/images/experience/${pet.sprite}.png'/>">
                <div><h2><c:out value="${pet.petName}"/></h2><p><c:out value="${pet.label}"/> · <c:out value="${pet.itemId}"/></p></div>
                <exp:entry label="${completedItems[pet.itemId] ? '완료한 체험 보기' : '나랑 살아볼래?'}" startUrl="${playUrl}" resumeUrl="${empty position ? '' : playUrl}" petName="${pet.petName}" progress="${position}"/>
            </section>
        </c:forEach>
    </div>
    <section class="entry-shelf" aria-labelledby="in-progress">
        <h2 id="in-progress">진행 중인 체험</h2>
        <c:if test="${empty progressByItem}"><p>아직 진행 중인 체험이 없어요.</p></c:if>
        <c:forEach items="${animals}" var="pet">
            <c:if test="${not empty progressByItem[pet.itemId]}">
                <c:url var="resumeUrl" value="/experience/preview.jsp"><c:param name="itemId" value="${pet.itemId}"/></c:url>
                <div class="entry-row">
                    <span><strong><c:out value="${pet.petName}"/></strong> · <c:out value="${progressByItem[pet.itemId]}"/></span>
                    <a href="<c:out value='${resumeUrl}'/>">이어서 하기</a>
                </div>
            </c:if>
        </c:forEach>
    </section>
</main>
</body>
</html>
