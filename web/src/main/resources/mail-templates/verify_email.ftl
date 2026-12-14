<#include "layout/header.ftl">

<h2 style="margin:0 0 16px;color:#1f3a5f;">Підтвердіть свою пошту</h2>

<p style="margin:0 0 16px;">Вітаємо, <b>${username?html}</b>! Ви зареєструвалися в каталозі BookApp.
  Щоб увійти, підтвердіть адресу електронної пошти.</p>

<p style="margin:0 0 16px;text-align:center;">
  <a href="${link}" style="display:inline-block;padding:10px 20px;background:#1f3a5f;color:#ffffff;text-decoration:none;border-radius:6px;">Підтвердити пошту</a>
</p>

<p style="margin:0 0 8px;font-size:13px;color:#667085;">Якщо кнопка не працює, відкрийте посилання: ${link}</p>
<p style="margin:0;font-size:13px;color:#667085;">Посилання спрацює один раз. Якщо ви не реєструвалися, просто проігноруйте цей лист.</p>

<#include "layout/footer.ftl">
