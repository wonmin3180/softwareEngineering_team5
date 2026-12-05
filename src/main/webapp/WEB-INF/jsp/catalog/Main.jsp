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
<%@ include file="../common/IncludeTop.jsp"%>
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/experience-entry.css" />

<div id="Main">
        <dialog class="experience-welcome" id="experience-welcome" aria-labelledby="experience-welcome-title">
            <div class="experience-welcome-card">
                <button type="button" class="experience-welcome-close" aria-label="닫기">×</button>
                <h2 id="experience-welcome-title">나랑 살아볼래?</h2>
                <c:choose>
                    <c:when test="${sessionScope.accountBean != null && sessionScope.accountBean.authenticated && not empty sessionScope.accountBean.account.favouriteCategoryId}">
                        <p>관심 카테고리의 동물을 둘러보고 함께 사는 생활을 체험해 보세요.</p>
                        <c:url var="experienceCategoryUrl" value="/catalog/viewCategory">
                            <c:param name="categoryId" value="${sessionScope.accountBean.account.favouriteCategoryId}" />
                        </c:url>
                        <a class="experience-entry-button" data-welcome-continue href="${experienceCategoryUrl}">체험하기</a>
                    </c:when>
                    <c:when test="${sessionScope.accountBean != null && sessionScope.accountBean.authenticated}">
                        <p>선호 동물 카테고리를 설정해보세요.</p>
                        <a class="experience-entry-button" data-welcome-continue href="${pageContext.request.contextPath}/account/edit">선호 카테고리 설정</a>
                    </c:when>
                    <c:otherwise>
                        <p>로그인하고 관심 동물과 함께 사는 생활을 체험해 보세요.</p>
                        <a class="experience-entry-button" data-welcome-continue href="${pageContext.request.contextPath}/account">로그인하고 체험하기</a>
                    </c:otherwise>
                </c:choose>
                <label class="experience-dismiss"><input type="checkbox" id="experience-dismiss-today"> 오늘 다시 보지 않기</label>
            </div>
        </dialog>
        <script src="${pageContext.request.contextPath}/js/experience-welcome.js" defer></script>
    <div id="Sidebar">
        <div id="SidebarContent">
            <a href="${pageContext.request.contextPath}/catalog/viewCategory?categoryId=FISH"><img src="${pageContext.request.contextPath}/images/fish_icon.gif" /></a> <br />
            Saltwater, Freshwater <br />
            <a href="${pageContext.request.contextPath}/catalog/viewCategory?categoryId=DOGS"><img src="${pageContext.request.contextPath}/images/dogs_icon.gif" /></a> <br />
            Various Breeds <br />
            <a href="${pageContext.request.contextPath}/catalog/viewCategory?categoryId=CATS"><img src="${pageContext.request.contextPath}/images/cats_icon.gif" /></a> <br />
            Various Breeds, Exotic Varieties <br />
            <a href="${pageContext.request.contextPath}/catalog/viewCategory?categoryId=REPTILES"><img src="${pageContext.request.contextPath}/images/reptiles_icon.gif" /></a> <br />
            Lizards, Turtles, Snakes <br />
            <a href="${pageContext.request.contextPath}/catalog/viewCategory?categoryId=BIRDS"><img src="${pageContext.request.contextPath}/images/birds_icon.gif" /></a> <br />
            Exotic Varieties
        </div>
    </div>

    <div id="MainImage">
        <div id="MainImageContent">
            <map name="estoremap">
                <area alt="Birds" coords="72,2,280,250" href="${pageContext.request.contextPath}/catalog/viewCategory?categoryId=BIRDS" shape="RECT" />
                <area alt="Fish" coords="2,180,72,250" href="${pageContext.request.contextPath}/catalog/viewCategory?categoryId=FISH" shape="RECT" />
                <area alt="Dogs" coords="60,250,130,320" href="${pageContext.request.contextPath}/catalog/viewCategory?categoryId=DOGS" shape="RECT" />
                <area alt="Reptiles" coords="140,270,210,340" href="${pageContext.request.contextPath}/catalog/viewCategory?categoryId=REPTILES" shape="RECT" />
                <area alt="Cats" coords="225,240,295,310" href="${pageContext.request.contextPath}/catalog/viewCategory?categoryId=CATS" shape="RECT" />
                <area alt="Birds" coords="280,180,350,250" href="${pageContext.request.contextPath}/catalog/viewCategory?categoryId=BIRDS" shape="RECT" />
            </map>
            <img height="355" src="${pageContext.request.contextPath}/images/splash.gif" align="middle" usemap="#estoremap" width="350" />
        </div>
    </div>

    <div id="Separator">&nbsp;</div>
</div>

<%@ include file="../common/IncludeBottom.jsp"%>
