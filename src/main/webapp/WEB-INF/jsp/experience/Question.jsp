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
    <c:set var="observation" value="${animalSprite eq 'tiger-shark' or animalSprite eq 'snake'}"/>
    <title><c:out value="${petName}"/>의 ${observation ? '관찰' : '돌봄'} 체험 · JPetStore</title>
    <link rel="stylesheet" href="<c:url value='/css/experience-play.css'/>">
</head>
<body>
<main class="play">
    <nav class="topbar" aria-label="체험 메뉴">
        <a href="<c:url value='/reports'/>">
            ← 체험 나가기
        </a>
        <span>나랑 살아볼래?</span>
    </nav>
    <c:set var="seasonalGuide" value="4일 동안 봄·여름·가을·겨울을 하루씩 체험해요."/>
    <header class="day-header">
        <p class="progress">${currentDay}일차</p>
        <h1><c:out value="${dayTitle}"/></h1>
        <c:if test="${totalDays == 7 && currentDay == 4 && questionNumber == 1}">
            <p class="seasonal-guide">${seasonalGuide}</p>
        </c:if>
        <div class="day-dots" aria-hidden="true">
            <c:forEach begin="1" end="4" var="number">
                <span class="${!dayComplete && number == questionNumber ? 'current' : ''} ${dayComplete || number < questionNumber ? 'done' : ''}"></span>
            </c:forEach>
        </div>
    </header>
    <exp:scene petName="${petName}" categoryId="${categoryId}" sprite="${animalSprite}" spriteUrl="${spriteUrl}"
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
                        <c:if test="${not empty reportUrl}"><a href="<c:out value='${reportUrl}'/>">내 리포트 보기</a></c:if>
                        <c:if test="${totalDays == 3 && not empty extendUrl}">
                            <div class="seasonal-extension">
                                <h3>${observation ? '4일 더 관찰하기' : '4일 더 살아보기'}</h3>
                                <p>${seasonalGuide}</p>
                                <c:choose>
                                    <c:when test="${preview}">
                                        <form data-lock-submit method="post" action="<c:out value='${answerUrl}'/>">
                                            <input type="hidden" name="questionId" value="<c:out value='${questionId}'/>">
                                            <input type="hidden" name="action" value="extend">
                                            <button type="submit">4일 더 이어하기</button>
                                        </form>
                                    </c:when>
                                    <c:otherwise>
                                        <a class="secondary" href="<c:out value='${extendUrl}'/>">4일 더 이어하기</a>
                                    </c:otherwise>
                                </c:choose>
                            </div>
                        </c:if>
                    </c:when>
                    <c:otherwise><h2>${currentDay}일차 ${observation ? '관찰을' : '돌봄을'} 마쳤어요</h2></c:otherwise>
                </c:choose>
                <c:if test="${!reportStage}">
                    <details>
                        <summary>오늘의 질문과 답변 보기</summary>
                        <ol class="answer-list">
                            <c:forEach var="turn" items="${dayAnswers}">
                                <li><%@ include file="Turn.jspf" %></li>
                            </c:forEach>
                        </ol>
                    </details>
                    <c:choose>
                        <c:when test="${canExtend or canFinish}">
                            <div class="seasonal-extension">
                                <h3>${observation ? '4일 더 관찰하기' : '4일 더 살아보기'}</h3>
                                <c:if test="${canExtend}"><p>${seasonalGuide}</p></c:if>
                                <div class="experience-actions">
                                    <c:if test="${canExtend}">
                                        <form data-lock-submit method="post" action="<c:out value='${answerUrl}'/>">
                                            <input type="hidden" name="questionId" value="<c:out value='${questionId}'/>">
                                            <input type="hidden" name="action" value="extend">
                                            <button type="submit">4일 더 이어하기</button>
                                        </form>
                                    </c:if>
                                    <c:if test="${canFinish}">
                                        <form data-lock-submit method="post" action="<c:out value='${answerUrl}'/>">
                                            <input type="hidden" name="questionId" value="<c:out value='${questionId}'/>">
                                            <input type="hidden" name="action" value="finish">
                                            <button class="secondary-button" type="submit">3일 체험 마치기</button>
                                        </form>
                                    </c:if>
                                </div>
                            </div>
                        </c:when>
                        <c:otherwise>
                            <form data-lock-submit method="post" action="<c:out value='${answerUrl}'/>">
                                <input type="hidden" name="questionId" value="<c:out value='${questionId}'/>">
                                <input type="hidden" name="action" value="nextDay">
                                <button type="submit">다음 날로</button>
                            </form>
                        </c:otherwise>
                    </c:choose>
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
                <button type="submit">답변 저장</button>
            </form>
        </c:otherwise>
    </c:choose>
</main>
<script src="<c:url value='/js/experience-play.js'/>" defer></script>
</body>
</html>
