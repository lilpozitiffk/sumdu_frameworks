<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="uk">
<head>
    <meta charset="UTF-8">
    <title><c:out value="${book.title()}"/></title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/style.css">
</head>
<body>
<p><a href="${pageContext.request.contextPath}/books">← до каталогу</a></p>
<h1><c:out value="${book.title()}"/></h1>
<p class="muted"><c:out value="${book.author()}"/>, ${book.pubYear()}</p>

<h2>Відгуки (${comments.totalElements()})</h2>
<c:if test="${empty comments.items()}">
    <p class="muted">Відгуків ще немає</p>
</c:if>
<c:forEach var="cm" items="${comments.items()}">
    <div class="comment">
        <b><c:out value="${cm.author()}"/></b> <span class="muted">${cm.createdAt()}</span>
        <form method="post" action="${pageContext.request.contextPath}/comments" style="display:inline">
            <input type="hidden" name="bookId" value="${book.id()}">
            <input type="hidden" name="commentId" value="${cm.id()}">
            <input type="hidden" name="_method" value="delete">
            <button>видалити</button>
        </form>
        <br><c:out value="${cm.text()}"/>
    </div>
</c:forEach>

<div class="pager">
    <c:if test="${comments.page() > 0}">
        <a href="?page=${comments.page() - 1}">← новіші</a>
    </c:if>
    <c:if test="${comments.page() + 1 < comments.totalPages()}">
        <a href="?page=${comments.page() + 1}">старіші →</a>
    </c:if>
</div>

<h3>Залишити відгук</h3>
<form method="post" action="${pageContext.request.contextPath}/comments" class="stack">
    <input type="hidden" name="bookId" value="${book.id()}">
    <input name="author" placeholder="Ваше ім'я" maxlength="64" required>
    <textarea name="text" placeholder="Текст відгуку" maxlength="1000" required></textarea>
    <button>Надіслати</button>
</form>
<p class="muted">Відгук можна видалити лише протягом 24 годин після створення.</p>
</body>
</html>
