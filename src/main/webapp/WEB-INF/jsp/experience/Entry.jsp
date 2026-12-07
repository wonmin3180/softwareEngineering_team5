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
<html lang="ko">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">

    <title>리포트 보관함 · JPetStore</title>

    <link rel="stylesheet"
          href="<c:url value='/css/experience-play.css'/>">
    <link rel="stylesheet"
          href="<c:url value='/css/experience-entry.css'/>">
</head>

<body>
<main class="play">
    <nav class="topbar" aria-label="체험 메뉴">
        <a href="<c:url value='/catalog'/>">← JPetStore</a>
        <span>나랑 살아볼래?</span>
    </nav>

    <h1 class="entry-title">리포트 보관함</h1>

    <section class="entry-shelf" aria-labelledby="in-progress">
        <h2 id="in-progress">진행 중인 체험</h2>

        <c:if test="${empty activeExperiences}">
            <p>아직 진행 중인 체험이 없어요.</p>
        </c:if>

        <c:forEach items="${activeExperiences}" var="experience">
            <div class="entry-row">
                <span>
                    <strong>
                        <c:out value="${experience.petName}"/>
                    </strong>

                    · <c:out value="${experience.animalLabel}"/>
                    · <c:out value="${experience.currentDay}"/>일차
                    / 총 <c:out value="${experience.totalDays}"/>일
                </span>

                <a href="<c:out value='${experience.resumeUrl}'/>">
                    이어서 하기
                </a>
            </div>
        </c:forEach>
    </section>

    <section class="entry-shelf" aria-labelledby="reports">
        <h2 id="reports">완료 리포트</h2>

        <c:forEach items="${completedReports}" var="report">
            <div class="entry-row">
                <span>
                    <strong>
                        <c:out value="${report.petName}"/>
                    </strong>

                    · <c:out value="${report.animalLabel}"/>
                    · <c:out value="${report.totalDays}"/>일 체험 완료
                    · 리포트 #<c:out value="${report.reportId}"/>
                </span>

                <a href="<c:out value='${report.reportUrl}'/>">
                    리포트 보기
                </a>
            </div>
        </c:forEach>

        <c:if test="${empty completedReports}">
            <p>생성된 리포트가 없어요. 지금 체험해볼까요?</p>
        </c:if>

        <a class="experience-entry-button"
           href="<c:url value='/catalog'/>">
            체험하러 가기
        </a>
    </section>
</main>
</body>
</html>