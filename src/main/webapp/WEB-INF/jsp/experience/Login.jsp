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
<%@ include file="../common/IncludeTop.jsp" %>
<div id="Catalog">
    <div class="login-card">
        <h2>로그인이 필요합니다</h2>
        <p>체험 기록은 회원 계정에 저장됩니다. JPetStore에서 로그인한 뒤 체험을 다시 열어 주세요.</p>
        <c:url var="accountUrl" value="/account"/>
        <a class="Button" href="${accountUrl}">로그인하기</a>
        <c:if test="${not empty returnUrl}">
            <p><small>로그인 후 돌아올 체험: <c:out value="${returnUrl}"/></small></p>
        </c:if>
    </div>
</div>
<%@ include file="../common/IncludeBottom.jsp" %>
