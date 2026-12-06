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
    <title><c:out value="${petName}"/>의 돌봄 체험 · JPetStore</title>
    <link rel="stylesheet" href="<c:url value='/css/experience-play.css'/>">
</head>
<body>
<main class="play">
    <nav class="topbar" aria-label="체험 메뉴">
        <c:choose>
            <c:when test="${preview}"><a href="<c:url value='/experience/entry.jsp'/>">← 체험 나가기</a></c:when>
            <c:otherwise><a href="<c:url value='/catalog'/>">← JPetStore</a></c:otherwise>
        </c:choose>
        <span>나랑 살아볼래?</span>
    </nav>
    <header class="day-header">
        <p class="progress">${currentDay}일차 · ${questionNumber}/4</p>
        <h1><c:out value="${dayTitle}"/></h1>
        <div class="day-dots" aria-hidden="true">
            <c:forEach begin="1" end="4" var="number">
                <span class="${!dayComplete && number == questionNumber ? 'current' : ''} ${dayComplete || number < questionNumber ? 'done' : ''}"></span>
            </c:forEach>
        </div>
    </header>
    <exp:scene petName="${petName}" categoryId="${categoryId}" productId="${productId}" spriteUrl="${spriteUrl}"
               sceneAction="${sceneAction}" actionSpriteUrl="${actionSpriteUrl}"/>
    <c:choose>
        <c:when test="${not empty generationState}">
            <%@ include file="Generation.jspf" %>
        </c:when>
        <c:when test="${dayComplete}">
            <section class="question">
                <c:choose>
                    <c:when test="${reportStage}">
                        <h2>체험을 마쳤어요</h2>
                        <p>${totalDays}일 동안 작성한 답변 ${savedCount}개를 모두 저장했어요.</p>
                        <c:choose>
                            <c:when test="${not empty reportUrl}"><a href="<c:out value='${reportUrl}'/>">내 리포트 보기</a></c:when>
                            <c:when test="${preview}"><p>예시 리포트 생성 단계가 끝났어요.</p></c:when>
                        </c:choose>
                    </c:when>
                    <c:otherwise><h2>${currentDay}일차 돌봄을 마쳤어요</h2></c:otherwise>
                </c:choose>
                <details>
                    <summary>오늘 저장된 답변 4개 보기</summary>
                    <ol class="answer-list">
                        <c:forEach var="answer" items="${dayAnswers}"><li><c:out value="${answer}"/></li></c:forEach>
                    </ol>
                </details>
                <c:if test="${!reportStage && (preview || (canNextDay && !canExtend))}">
                    <form data-lock-submit method="post" action="<c:out value='${answerUrl}'/>">
                        <input type="hidden" name="questionId" value="<c:out value='${questionId}'/>">
                        <input type="hidden" name="action" value="nextDay">
                        <c:if test="${preview}"><%@ include file="SimulateFailure.jspf" %></c:if>
                        <button type="submit">다음 날로</button>
                    </form>
                </c:if>
                <c:if test="${canExtend && !preview}">
                    <form data-lock-submit method="post" action="<c:out value='${answerUrl}'/>">
                        <input type="hidden" name="questionId" value="<c:out value='${questionId}'/>">
                        <input type="hidden" name="action" value="finish">
                        <button type="submit">3일 체험 마치고 리포트 보기</button>
                    </form>
                    <form data-lock-submit method="post" action="<c:out value='${answerUrl}'/>">
                        <input type="hidden" name="questionId" value="<c:out value='${questionId}'/>">
                        <input type="hidden" name="action" value="extend">
                        <button type="submit" class="secondary">7일 체험으로 연장</button>
                    </form>
                </c:if>
                <c:if test="${preview}">
                    <form data-lock-submit method="post" action="<c:out value='${answerUrl}'/>">
                        <input type="hidden" name="questionId" value="<c:out value='${questionId}'/>">
                        <input type="hidden" name="action" value="restart">
                        <button class="secondary" type="submit">처음부터 다시 체험하기</button>
                    </form>
                </c:if>
            </section>
        </c:when>
        <c:otherwise>
            <form class="question" id="question-form" data-preview="${preview}" method="post" action="<c:out value='${answerUrl}'/>">
                <c:if test="${not empty questionId}">
                    <input type="hidden" name="questionId" value="<c:out value='${questionId}'/>">
                </c:if>
                <fieldset>
                    <legend>
                        <span class="speaker"><c:out value="${petName}"/></span>
                        <span class="prompt"><c:out value="${questionText}"/></span>
                    </legend>
                    <c:choose>
                        <c:when test="${answerType == 'choice'}">
                            <div class="options">
                                <c:forEach var="option" items="${options}">
                                    <label class="option">
                                        <input type="radio" name="answer" value="<c:out value='${option}'/>"
                                               ${submittedAnswer == option ? 'checked' : ''} required>
                                        <span><c:out value="${option}"/></span>
                                    </label>
                                </c:forEach>
                            </div>
                        </c:when>
                        <c:otherwise>
                            <label for="answer">나의 답변</label>
                            <textarea id="answer" name="answer" rows="3" ${preview ? 'maxlength="600"' : ''} required><c:out value="${submittedAnswer}"/></textarea>
                        </c:otherwise>
                    </c:choose>
                </fieldset>
                <p id="save-error" class="error" role="alert"><c:out value="${saveError}"/></p>
                <c:if test="${preview && (questionNumber < 4 || currentDay == totalDays)}"><%@ include file="SimulateFailure.jspf" %></c:if>
                <button type="submit">답변 저장</button>
            </form>
        </c:otherwise>
    </c:choose>
    <c:if test="${preview}">
        <aside class="preview">
            <span>${totalDays == 7 ? '사계절 7일' : '기본 3일'} 미리보기 · 현재 세션에 임시 저장</span>
            <c:if test="${currentDay == 1 && questionNumber == 1 && !dayComplete && empty generationState}">
                <form data-lock-submit method="post" action="<c:out value='${answerUrl}'/>">
                    <input type="hidden" name="questionId" value="<c:out value='${questionId}'/>">
                    <input type="hidden" name="action" value="changeDuration">
                    <button type="submit" class="preview-mode">${totalDays == 7 ? '기본 3일로 변경' : '사계절 7일로 변경'}</button>
                </form>
                <c:choose>
                    <c:when test="${answerType == 'choice'}"><a href="<c:out value='${playUrl}'/>&amp;type=text">자유 입력형 보기 →</a></c:when>
                    <c:otherwise><a href="<c:out value='${playUrl}'/>&amp;type=choice">선택형 보기 →</a></c:otherwise>
                </c:choose>
            </c:if>
        </aside>
    </c:if>
</main>
<script src="<c:url value='/js/experience-play.js'/>" defer></script>
</body>
</html>
