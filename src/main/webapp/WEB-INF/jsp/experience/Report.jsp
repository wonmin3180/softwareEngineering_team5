<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html><html lang="ko"><head><meta charset="UTF-8"><title>체험 리포트</title></head>
<body><main><h1>체험 리포트</h1><h2>준비된 점</h2>
<c:forEach var="finding" items="${report.preparedPoints}">
<p><c:out value="${finding.description}"/></p>
</c:forEach><h2>보완할 점</h2>
<c:forEach var="finding" items="${report.improvementPoints}">
<p><c:out value="${finding.description}"/></p><p><c:out value="${finding.checkQuestion}"/></p>
</c:forEach></main></body></html>
