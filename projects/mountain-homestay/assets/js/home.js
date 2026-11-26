/* =========================================================
   云栖山舍 · index 页面脚本（外部 JavaScript）
   配合教材项目 6 / 7 的 JavaScript、对象、事件知识
   ========================================================= */

/* 首页外部 JavaScript：全屏图片轮播 + 日期默认值 */
(function () {
      var slides = document.querySelectorAll(".hero__slide");
      var dots = document.querySelectorAll(".hero__dot");
      var current = 0;
      var timer = null;

      function showSlide(index) {
        current = index;
        slides.forEach(function (slide, i) {
          slide.classList.toggle("is-active", i === index);
        });
        dots.forEach(function (dot, i) {
          dot.classList.toggle("is-active", i === index);
          dot.setAttribute("aria-pressed", i === index ? "true" : "false");
        });
      }

      dots.forEach(function (dot) {
        dot.addEventListener("click", function () {
          showSlide(Number(dot.getAttribute("data-slide")));
          restart();
        });
      });

      function play() {
        timer = window.setInterval(function () {
          showSlide((current + 1) % slides.length);
        }, 6000);
      }

      function stop() {
        if (timer) window.clearInterval(timer);
      }

      function restart() {
        stop();
        play();
      }

      var hero = document.querySelector(".hero");
      hero.addEventListener("mouseenter", stop);
      hero.addEventListener("mouseleave", play);

      if (!window.matchMedia("(prefers-reduced-motion: reduce)").matches) play();

      function toISO(date) {
        var y = date.getFullYear();
        var m = String(date.getMonth() + 1).padStart(2, "0");
        var d = String(date.getDate()).padStart(2, "0");
        return y + "-" + m + "-" + d;
      }

      var arrive = document.getElementById("arrive");
      var depart = document.getElementById("depart");
      var today = new Date();
      var firstNight = new Date(today.getTime() + 7 * 86400000);
      var secondNight = new Date(today.getTime() + 9 * 86400000);

      arrive.min = toISO(today);
      arrive.value = toISO(firstNight);
      depart.min = toISO(firstNight);
      depart.value = toISO(secondNight);

      arrive.addEventListener("change", function () {
        if (!arrive.value) return;
        var start = new Date(arrive.value + "T00:00:00");
        if (!depart.value || new Date(depart.value + "T00:00:00") <= start) {
          var next = new Date(start.getTime() + 2 * 86400000);
          depart.value = toISO(next);
        }
        depart.min = arrive.value;
      });
    })();
