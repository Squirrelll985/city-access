/* 花间集 · 前台交互 */
(function () {
  "use strict";

  var toastEl = document.getElementById("toast");
  var toastTimer = null;
  function toast(msg) {
    if (!toastEl) return;
    toastEl.textContent = msg;
    toastEl.classList.add("is-show");
    clearTimeout(toastTimer);
    toastTimer = setTimeout(function () { toastEl.classList.remove("is-show"); }, 2200);
  }
  window.hjToast = toast;

  /* 页头滚动阴影 */
  var header = document.getElementById("siteHeader");
  function onScroll() {
    if (!header) return;
    header.classList.toggle("is-stuck", window.scrollY > 10);
  }
  window.addEventListener("scroll", onScroll, { passive: true });
  onScroll();

  /* 移动端菜单 */
  var navToggle = document.getElementById("navToggle");
  var mainNav = document.getElementById("mainNav");
  if (navToggle && mainNav) {
    navToggle.addEventListener("click", function () { mainNav.classList.toggle("is-open"); });
  }

  /* 滚动渐显 */
  var reveals = document.querySelectorAll(".reveal");
  if ("IntersectionObserver" in window && reveals.length) {
    var io = new IntersectionObserver(function (entries) {
      entries.forEach(function (e) {
        if (e.isIntersecting) {
          e.target.classList.add("is-in");
          io.unobserve(e.target);
        }
      });
    }, { threshold: 0.12 });
    reveals.forEach(function (el, i) {
      el.style.transitionDelay = (i % 4) * 90 + "ms";
      io.observe(el);
    });
  } else {
    reveals.forEach(function (el) { el.classList.add("is-in"); });
  }

  /* 卡片快捷加入购物车 */
  function syncBadge(count) {
    var badge = document.getElementById("cartBadge");
    if (badge && typeof count !== "undefined") badge.textContent = count;
  }

  document.addEventListener("click", function (ev) {
    var addBtn = ev.target.closest(".quick-add");
    if (addBtn) {
      ev.preventDefault();
      var id = addBtn.getAttribute("data-id");
      var body = new FormData();
      body.append("product_id", id);
      body.append("quantity", 1);
      fetch("/cart/add", {
        method: "POST", body: body,
        headers: { "X-Requested-With": "XMLHttpRequest" }
      }).then(function (r) { return r.json(); }).then(function (data) {
        if (data.ok) {
          syncBadge(data.count);
          toast("已加入购物车");
          addBtn.textContent = "已加入";
          setTimeout(function () { addBtn.textContent = "加入购物车"; }, 1400);
        } else {
          toast(data.msg || "操作失败");
        }
      }).catch(function () { toast("网络异常，请稍后再试"); });
      return;
    }

    /* 收藏 */
    var favBtn = ev.target.closest(".fav-btn");
    if (favBtn) {
      ev.preventDefault();
      var fd = new FormData();
      fd.append("product_id", favBtn.getAttribute("data-id"));
      fetch("/favorite/toggle", { method: "POST", body: fd })
        .then(function (r) { return r.json(); })
        .then(function (data) {
          favBtn.classList.toggle("is-on", data.active);
          toast(data.active ? "已加入收藏" : "已取消收藏");
        });
      return;
    }
  });

  /* 数量步进 */
  document.addEventListener("click", function (ev) {
    var btn = ev.target.closest(".qty button");
    if (!btn) return;
    var box = btn.closest(".qty");
    var input = box.querySelector("input");
    var val = parseInt(input.value || "1", 10);
    val = btn.dataset.step === "up" ? val + 1 : Math.max(1, val - 1);
    input.value = val;
    input.dispatchEvent(new Event("change", { bubbles: true }));
  });

  /* 购物车数量与删除 */
  var cartRows = document.querySelectorAll("[data-cart-row]");
  function refreshCart(box, qty, pid) {
    var fd = new FormData();
    fd.append("product_id", pid);
    fd.append("quantity", qty);
    fetch("/cart/update", {
      method: "POST", body: fd,
      headers: { "X-Requested-With": "XMLHttpRequest" }
    }).then(function (r) { return r.json(); }).then(function (data) {
      syncBadge(data.count);
      var sub = box.querySelector("[data-subtotal]");
      if (sub) sub.textContent = "¥" + data.subtotal;
      document.querySelectorAll("[data-cart-total]").forEach(function (el) { el.textContent = "¥" + data.total; });
      document.querySelectorAll("[data-cart-payable]").forEach(function (el) { el.textContent = "¥" + data.payable; });
      document.querySelectorAll("[data-cart-shipping]").forEach(function (el) {
        el.textContent = data.shipping === "0.00" ? "免运费" : "¥" + data.shipping;
      });
      if ((parseInt(qty, 10) || 0) === 0) {
        var row = box.closest("[data-cart-row]");
        if (row) row.remove();
        if (!document.querySelector("[data-cart-row]")) location.reload();
      }
    });
  }

  cartRows.forEach(function (row) {
    var pid = row.getAttribute("data-cart-row");
    var input = row.querySelector("input[name='quantity']");
    var del = row.querySelector(".cart-del");
    if (input) {
      input.addEventListener("change", function () {
        var q = Math.max(1, parseInt(input.value || "1", 10));
        input.value = q;
        refreshCart(row, q, pid);
      });
    }
    if (del) {
      del.addEventListener("click", function (ev) {
        ev.preventDefault();
        refreshCart(row, 0, pid);
      });
    }
  });

  /* 详情页图册 */
  var gMain = document.getElementById("galleryMain");
  document.querySelectorAll("[data-gallery-thumb]").forEach(function (btn) {
    btn.addEventListener("click", function () {
      if (!gMain) return;
      gMain.src = btn.getAttribute("data-src");
      document.querySelectorAll("[data-gallery-thumb]").forEach(function (b) { b.classList.remove("is-on"); });
      btn.classList.add("is-on");
    });
  });

  /* 详情页标签 */
  document.querySelectorAll(".tab-head button").forEach(function (btn) {
    btn.addEventListener("click", function () {
      var name = btn.getAttribute("data-tab");
      document.querySelectorAll(".tab-head button").forEach(function (b) { b.classList.remove("is-on"); });
      document.querySelectorAll(".tab-panel").forEach(function (p) { p.classList.remove("is-on"); });
      btn.classList.add("is-on");
      var panel = document.getElementById("tab-" + name);
      if (panel) panel.classList.add("is-on");
    });
  });

  /* 地址选择 */
  document.querySelectorAll(".addr-option").forEach(function (item) {
    item.addEventListener("click", function () {
      document.querySelectorAll(".addr-option").forEach(function (i) { i.classList.remove("is-pick"); });
      item.classList.add("is-pick");
      var radio = item.querySelector("input");
      if (radio) radio.checked = true;
    });
  });

  /* 支付方式选择 */
  document.querySelectorAll(".pay-method, .pay-method-item").forEach(function (item) {
    item.addEventListener("click", function () {
      var group = item.parentElement.querySelectorAll(".pay-method, .pay-method-item");
      group.forEach(function (i) { i.classList.remove("is-pick"); });
      item.classList.add("is-pick");
      var radio = item.querySelector("input");
      if (radio) radio.checked = true;
    });
  });

  /* 评分星 */
  document.querySelectorAll("[data-star]").forEach(function (star) {
    star.addEventListener("click", function () {
      var value = parseInt(star.getAttribute("data-star"), 10);
      var wrap = star.parentElement;
      wrap.querySelector("input[name='rating']").value = value;
      wrap.querySelectorAll("[data-star]").forEach(function (s) {
        s.textContent = parseInt(s.getAttribute("data-star"), 10) <= value ? "★" : "☆";
      });
    });
  });

  /* 订阅 */
  window.hjSubscribe = function (ev) {
    ev.preventDefault();
    toast("订阅成功，下一封手记会发到你的邮箱");
    ev.target.reset();
    return false;
  };

  /* 需要登录的操作提示 */
  document.querySelectorAll("[data-need-login]").forEach(function (el) {
    el.addEventListener("click", function (ev) {
      ev.preventDefault();
      toast("请先登录后再操作");
      setTimeout(function () { location.href = "/login"; }, 700);
    });
  });
})();
