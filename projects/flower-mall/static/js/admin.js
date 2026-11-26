/* 花间集 · 后台交互 */
(function () {
  "use strict";

  /* 二次确认 */
  document.addEventListener("submit", function (ev) {
    var form = ev.target;
    if (form.dataset.confirm && !window.confirm(form.dataset.confirm)) {
      ev.preventDefault();
    }
  });

  /* 折线图：纯 SVG 绘制，不依赖第三方图表库 */
  window.drawLineChart = function (el, labels, values, color) {
    if (!el) return;
    var NS = "http://www.w3.org/2000/svg";
    var W = el.clientWidth || 720, H = 246;
    var padL = 44, padR = 16, padT = 18, padB = 34;
    el.innerHTML = "";
    var svg = document.createElementNS(NS, "svg");
    svg.setAttribute("viewBox", "0 0 " + W + " " + H);
    svg.setAttribute("class", "chart-svg");

    var max = Math.max.apply(null, values.concat([100]));
    max = Math.ceil(max / 100) * 100;
    var steps = 4;

    /* 网格与 Y 轴刻度 */
    for (var i = 0; i <= steps; i++) {
      var y = padT + (H - padT - padB) * i / steps;
      var line = document.createElementNS(NS, "line");
      line.setAttribute("x1", padL); line.setAttribute("x2", W - padR);
      line.setAttribute("y1", y); line.setAttribute("y2", y);
      line.setAttribute("stroke", "#eee9e0");
      line.setAttribute("stroke-width", "1");
      svg.appendChild(line);

      var t = document.createElementNS(NS, "text");
      t.setAttribute("x", padL - 10); t.setAttribute("y", y + 4);
      t.setAttribute("text-anchor", "end");
      t.setAttribute("font-size", "10");
      t.setAttribute("fill", "#a9a29a");
      t.textContent = Math.round(max - max * i / steps);
      svg.appendChild(t);
    }

    var n = values.length;
    var stepX = (W - padL - padR) / Math.max(n - 1, 1);
    var pts = values.map(function (v, idx) {
      return [
        padL + stepX * idx,
        padT + (H - padT - padB) * (1 - v / max)
      ];
    });

    /* 面积 */
    var area = "M" + pts[0][0] + "," + (H - padB);
    pts.forEach(function (p) { area += " L" + p[0] + "," + p[1]; });
    area += " L" + pts[n - 1][0] + "," + (H - padB) + " Z";
    var path = document.createElementNS(NS, "path");
    path.setAttribute("d", area);
    path.setAttribute("fill", "rgba(44,68,56,.07)");
    svg.appendChild(path);

    /* 折线 */
    var d = "M" + pts[0][0] + "," + pts[0][1];
    pts.slice(1).forEach(function (p) { d += " L" + p[0] + "," + p[1]; });
    var poly = document.createElementNS(NS, "path");
    poly.setAttribute("d", d);
    poly.setAttribute("fill", "none");
    poly.setAttribute("stroke", color || "#2c4438");
    poly.setAttribute("stroke-width", "1.6");
    svg.appendChild(poly);

    /* 数据点与横轴标签 */
    pts.forEach(function (p, idx) {
      var c = document.createElementNS(NS, "circle");
      c.setAttribute("cx", p[0]); c.setAttribute("cy", p[1]); c.setAttribute("r", "3");
      c.setAttribute("fill", "#fff"); c.setAttribute("stroke", color || "#2c4438");
      c.setAttribute("stroke-width", "1.6");
      svg.appendChild(c);

      var tx = document.createElementNS(NS, "text");
      tx.setAttribute("x", p[0]); tx.setAttribute("y", H - 12);
      tx.setAttribute("text-anchor", "middle");
      tx.setAttribute("font-size", "10.5");
      tx.setAttribute("fill", "#a9a29a");
      tx.textContent = labels[idx];
      svg.appendChild(tx);
    });

    el.appendChild(svg);
  };
})();
