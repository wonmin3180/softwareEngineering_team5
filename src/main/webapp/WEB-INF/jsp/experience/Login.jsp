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
<html lang="ko"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>체험 로그인 · JPetStore</title><link rel="stylesheet" href="<c:url value='/css/experience-play.css'/>"></head>
<body><main class="play">
    <nav class="topbar"><a href="<c:url value='/catalog'/>">← JPetStore</a><span>나랑 살아볼래?</span></nav>
    <section class="login-card">
        <h1>로그인이 필요해요</h1>
        <p>체험 기록은 회원별로 관리돼요. 새 탭에서 로그인한 뒤 이 화면으로 돌아와 주세요.</p>
        <a class="login-link" target="_blank" rel="noopener" href="<c:url value='/account'/>">JPetStore 로그인 (새 탭)</a>
        <a href="<c:out value='${returnUrl}'/>">로그인 후 계속하기</a>
    </section>
</main></body></html>
