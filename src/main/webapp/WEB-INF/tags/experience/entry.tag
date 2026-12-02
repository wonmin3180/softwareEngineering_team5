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
<%@ attribute name="label" required="true" %>
<%@ attribute name="startUrl" required="true" %>
<%@ attribute name="resumeUrl" required="false" %>
<%@ attribute name="petName" required="false" %>
<%@ attribute name="progress" required="false" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<link rel="stylesheet" href="<c:url value='/css/experience-entry.css'/>">
<script type="module" src="<c:url value='/js/experience-entry.js'/>"></script>
<c:choose>
    <c:when test="${empty resumeUrl}">
        <a class="experience-entry-button" href="<c:out value='${startUrl}'/>"><c:out value="${label}"/></a>
    </c:when>
    <c:otherwise>
        <div class="experience-entry">
            <a class="experience-entry-button" href="<c:out value='${resumeUrl}'/>" data-open-resume><c:out value="${label}"/></a>
            <dialog class="experience-resume" aria-label="진행 중인 체험 이어하기">
                <h2>진행 중인 체험이 있어요. 이어서 할까요?</h2>
                <p><c:out value="${petName}"/> · <c:out value="${progress}"/></p>
                <div class="resume-actions">
                    <form method="dialog"><button type="submit" autofocus>닫기</button></form>
                    <a class="experience-entry-button" href="<c:out value='${resumeUrl}'/>">이어서 하기</a>
                </div>
            </dialog>
        </div>
    </c:otherwise>
</c:choose>
