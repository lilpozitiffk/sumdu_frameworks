<#include "layout/header.ftl">

<h2 style="margin:0 0 16px;color:#1f3a5f;">Нова книга додана до каталогу</h2>

<div style="background:#f8fafc;border:1px solid #d9dee5;border-left:4px solid #1f3a5f;border-radius:6px;padding:16px;">
  <p style="margin:0 0 8px;"><b>Назва:</b> ${title?html}</p>
  <p style="margin:0 0 8px;"><b>Автор:</b> ${author?html}</p>
  <p style="margin:0 0 8px;"><b>Рік видання:</b> ${year}</p>
  <p style="margin:0;"><b>Додано:</b> ${added?string("yyyy-MM-dd HH:mm")}</p>
</div>

<#if year?number < 2000>
  <p style="margin:16px 0 0;padding:8px 12px;background:#fff4e5;border:1px solid #f5c26b;border-radius:6px;color:#8a5300;">
    <b>Раритетне видання!</b> Книга видана до 2000 року.
  </p>
</#if>

<#if comments?? && comments?size gt 0>
  <h3>Відгуки</h3>
  <ul>
    <#list comments as c>
      <li><b>${c.author?html}</b>: ${c.text?html}</li>
    </#list>
  </ul>
</#if>

<p style="margin:24px 0 0;text-align:center;">
  <a href="${link}" style="display:inline-block;padding:10px 20px;background:#1f3a5f;color:#ffffff;text-decoration:none;border-radius:6px;">Відкрити книгу в каталозі</a>
</p>

<#include "layout/footer.ftl">
