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
<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%@ attribute name="petName" required="true" %>
<%@ attribute name="categoryId" required="false" %>
<%@ attribute name="productId" required="false" %>
<%@ attribute name="spriteUrl" required="false" %>
<%@ attribute name="sceneAction" required="false" %>
<%@ attribute name="actionSpriteUrl" required="false" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:choose>
    <c:when test="${categoryId eq 'CATS'}"><c:set var="sprite" value="ginger-cat"/></c:when>
    <c:when test="${categoryId eq 'DOGS'}"><c:set var="sprite" value="retriever"/></c:when>
    <c:when test="${categoryId eq 'FISH'}"><c:set var="sprite" value="goldfish"/></c:when>
    <c:when test="${categoryId eq 'BIRDS'}"><c:set var="sprite" value="parrot"/></c:when>
    <c:when test="${productId eq 'RP-SN-01'}"><c:set var="sprite" value="snake"/></c:when>
    <c:when test="${categoryId eq 'REPTILES'}"><c:set var="sprite" value="iguana"/></c:when>
    <c:otherwise><c:set var="sprite" value="paw"/></c:otherwise>
</c:choose>
<c:set var="motion" value="IDLE"/>
<c:if test="${sceneAction eq 'FEED' or (sceneAction eq 'WALK' and categoryId eq 'DOGS') or (sceneAction eq 'SWIM' and categoryId eq 'FISH') or (sceneAction eq 'HOP' and categoryId eq 'BIRDS') or (sceneAction eq 'LOOK' and categoryId eq 'CATS')}">
    <c:set var="motion" value="${sceneAction}"/>
</c:if>
<c:url value="/images/experience/${sprite}.png" var="builtIn"/>
<c:set var="base" value="${empty spriteUrl ? builtIn : spriteUrl}"/>
<div class="scene" data-species="<c:out value='${sprite}'/>" data-motion="<c:out value='${motion}'/>">
    <span class="scene-ground" aria-hidden="true"></span>
    <picture>
        <c:if test="${not empty actionSpriteUrl}">
            <source media="(prefers-reduced-motion: no-preference)" srcset="<c:out value='${actionSpriteUrl}'/>">
        </c:if>
        <img class="pet" src="<c:out value='${base}'/>" data-base="<c:out value='${base}'/>" data-builtin="<c:out value='${builtIn}'/>" alt="<c:out value='${petName}'/>의 픽셀 캐릭터">
    </picture>
    <c:if test="${motion eq 'FEED'}"><span class="pet-food" aria-hidden="true"></span></c:if>
</div>
