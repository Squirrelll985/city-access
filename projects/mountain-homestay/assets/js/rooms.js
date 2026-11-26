/* =========================================================
   云栖山舍 · rooms 页面脚本（外部 JavaScript）
   配合教材项目 6 / 7 的 JavaScript、对象、事件知识
   ========================================================= */

/* 客房页外部 JavaScript：按房型分类筛选 */
(function () {
      var tabs = document.querySelectorAll(".filter-tab");
      var cards = document.querySelectorAll("#roomList .stay-card");
      var note = document.getElementById("filterNote");
      var labels = {
        all: "全部房型",
        mountain: "山景房",
        courtyard: "庭院房",
        family: "亲子房",
        terrace: "露台房"
      };

      tabs.forEach(function (tab) {
        tab.addEventListener("click", function () {
          var filter = tab.getAttribute("data-filter");
          var count = 0;

          tabs.forEach(function (item) {
            var active = item === tab;
            item.classList.toggle("is-active", active);
            item.setAttribute("aria-pressed", active ? "true" : "false");
          });

          cards.forEach(function (card) {
            var match = filter === "all" || card.getAttribute("data-category") === filter;
            card.classList.toggle("is-hidden", !match);
            card.classList.remove("is-filtering");
            if (match) {
              count = count + 1;
              void card.offsetWidth;
              card.classList.add("is-filtering");
            }
          });

          note.textContent = "当前显示 " + count + " 间 · " + labels[filter];
        });
      });
    })();
