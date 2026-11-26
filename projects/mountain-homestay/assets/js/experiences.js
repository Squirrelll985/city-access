/* =========================================================
   云栖山舍 · experiences 页面脚本（外部 JavaScript）
   配合教材项目 6 / 7 的 JavaScript、对象、事件知识
   ========================================================= */

/* 体验页外部 JavaScript：图片灯箱 */
(function () {
      var lightbox = document.getElementById("lightbox");
      var lightboxImg = document.getElementById("lightboxImg");
      var lightboxCaption = document.getElementById("lightboxCaption");
      var closeButton = document.getElementById("lightboxClose");
      var items = document.querySelectorAll(".gallery-item");
      var lastFocus = null;

      function openLightbox(item) {
        var img = item.querySelector("img");
        lastFocus = item;
        lightboxImg.src = img.src;
        lightboxImg.alt = img.alt;
        lightboxCaption.textContent = item.getAttribute("data-caption") || "";
        lightbox.classList.add("is-open");
        lightbox.setAttribute("aria-hidden", "false");
        document.body.classList.add("no-scroll");
        closeButton.focus();
      }

      function closeLightbox() {
        lightbox.classList.remove("is-open");
        lightbox.setAttribute("aria-hidden", "true");
        document.body.classList.remove("no-scroll");
        if (lastFocus) lastFocus.focus();
      }

      items.forEach(function (item) {
        item.addEventListener("click", function () {
          openLightbox(item);
        });
      });

      closeButton.addEventListener("click", closeLightbox);

      lightbox.addEventListener("click", function (event) {
        if (event.target === lightbox) closeLightbox();
      });

      document.addEventListener("keydown", function (event) {
        if (event.key === "Escape" && lightbox.classList.contains("is-open")) closeLightbox();
      });
    })();
