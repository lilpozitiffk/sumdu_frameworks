<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="uk">
<head>
    <meta charset="UTF-8">
    <title>Каталог книг</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/style.css">
</head>
<body>
<h1>Каталог книг</h1>

<form method="get" action="${pageContext.request.contextPath}/books">
    <input name="q" value="<c:out value='${q}'/>" placeholder="Назва або автор">
    <select name="sort">
        <option value="id" ${sort == 'id' ? 'selected' : ''}>id ↑</option>
        <option value="title" ${sort == 'title' ? 'selected' : ''}>назва ↑</option>
        <option value="title,desc" ${sort == 'title,desc' ? 'selected' : ''}>назва ↓</option>
        <option value="author" ${sort == 'author' ? 'selected' : ''}>автор ↑</option>
        <option value="pubYear,desc" ${sort == 'pubYear,desc' ? 'selected' : ''}>рік ↓</option>
    </select>
    <select name="size">
        <option ${size == 5 ? 'selected' : ''}>5</option>
        <option ${size == 10 ? 'selected' : ''}>10</option>
        <option ${size == 20 ? 'selected' : ''}>20</option>
    </select>
    <button>Знайти</button>
</form>

<c:choose>
    <c:when test="${empty books.items()}">
        <p class="muted">Нічого не знайдено</p>
    </c:when>
    <c:otherwise>
        <table>
            <tr><th>#</th><th>Назва</th><th>Автор</th><th>Рік</th></tr>
            <c:forEach var="b" items="${books.items()}">
                <tr>
                    <td>${b.id()}</td>
                    <td><a href="${pageContext.request.contextPath}/books/${b.id()}"><c:out value="${b.title()}"/></a></td>
                    <td><c:out value="${b.author()}"/></td>
                    <td>${b.pubYear()}</td>
                </tr>
            </c:forEach>
        </table>
    </c:otherwise>
</c:choose>

<div class="pager">
    <c:if test="${books.page() > 0}">
        <c:url var="prev" value="/books">
            <c:param name="q" value="${q}"/><c:param name="sort" value="${sort}"/>
            <c:param name="size" value="${size}"/><c:param name="page" value="${books.page() - 1}"/>
        </c:url>
        <a href="${prev}">← попередня</a>
    </c:if>
    <span>сторінка ${books.page() + 1} з ${books.totalPages() == 0 ? 1 : books.totalPages()}, усього ${books.totalElements()}</span>
    <c:if test="${books.page() + 1 < books.totalPages()}">
        <c:url var="next" value="/books">
            <c:param name="q" value="${q}"/><c:param name="sort" value="${sort}"/>
            <c:param name="size" value="${size}"/><c:param name="page" value="${books.page() + 1}"/>
        </c:url>
        <a href="${next}">наступна →</a>
    </c:if>
</div>

<p class="muted">JSON API: <a href="${pageContext.request.contextPath}/api/books">/api/books</a></p>
</body>
</html>
