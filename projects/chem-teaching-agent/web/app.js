(function () {
  "use strict";

  var state = { meta: null, samples: [], last: null, busy: false };
  var $ = function (id) { return document.getElementById(id); };

  function esc(s) {
    return String(s == null ? "" : s)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;");
  }

  function chars(text) {
    return (text || "").replace(/\s/g, "").length;
  }

  function brief(text, n) {
    var t = (text || "").replace(/\s+/g, " ").trim();
    return t.length > n ? t.slice(0, n) + "……" : t;
  }

  function toast(msg) {
    var el = $("toast");
    el.textContent = msg;
    el.classList.remove("hidden");
    clearTimeout(el._t);
    el._t = setTimeout(function () { el.classList.add("hidden"); }, 2200);
  }

  function updateCounter() {
    var text = $("body").value;
    var c = chars(text);
    $("charCount").textContent = c.toLocaleString("en-US");
    var paras = text.split(/\n+/).filter(function (p) { return p.trim(); }).length;
    var times = (text.match(/\d{1,2}\s*(分钟|min)/g) || []).length;
    var qs = (text.match(/[？?]/g) || []).length;
    $("pvChars").textContent = c.toLocaleString("en-US");
    $("pvParas").textContent = paras;
    $("pvTime").textContent = times;
    $("pvQ").textContent = qs;
    $("pvType").textContent = $("docType").value;

    if (c > 0) {
      $("empty").classList.add("hidden");
      $("report").classList.add("hidden");
      $("preview").classList.remove("hidden");
    } else {
      $("preview").classList.add("hidden");
      $("report").classList.add("hidden");
      $("empty").classList.remove("hidden");
    }
  }

  function fill(item) {
    $("topic").value = item.topic || "";
    $("stage").value = item.stage || "高中必修";
    $("docType").value = item.doc_type || "教学设计";
    $("body").value = item.text || "";
    updateCounter();
  }

  function repClass(level) {
    if (level === "充分") return "ok";
    if (level === "一般") return "mid";
    return "low";
  }

  function badge(level) {
    if (level === "硬伤") return '<span class="badge hard">硬伤</span>';
    if (level === "建议") return '<span class="badge soft">建议</span>';
    return '<span class="badge opt">可选</span>';
  }

  function renderNotice(r) {
    state.last = r;
    var tips = (r.tips || []).map(function (t) { return "<li>" + esc(t) + "</li>"; }).join("");
    $("report").innerHTML =
      '<div class="notice"><div class="nt-mark">!</div><div><h3>' + esc(r.message) + "</h3>" +
      '<p>材料补齐后重新点“开始诊断”即可。现在给分数没有意义，所以先停在这一步。</p>' +
      '<ul class="nt-tips">' + tips + "</ul>" +
      '<p class="nt-meta">当前 ' + r.meta.chars + " 字 · 建议 800 字以上 · 少于 300 字不出评分</p></div></div>";
    $("empty").classList.add("hidden");
    $("preview").classList.add("hidden");
    $("report").classList.remove("hidden");
    window.__ready = true;
  }

  function render(r) {
    if (r.insufficient) { renderNotice(r); return; }
    state.last = r;
    var s = r.score;
    var band = s.total >= 85 ? "" : s.total >= 70 ? "warn" : "bad";
    var h = [];

    h.push('<div class="rp-head"><div>');
    h.push('<div class="rp-kicker">诊断报告 · ' + esc(r.meta.topic) + "</div>");
    h.push('<div class="rp-sub">' + esc(r.meta.stage) + "　" + esc(r.meta.doc_type) +
      "　" + r.meta.chars.toLocaleString("en-US") + " 字　" + esc(r.meta.generated_at) +
      "　提示词 " + esc(r.meta.prompt_version) + "</div>");
    h.push('</div><div class="score"><b>' + s.total + "</b><span>/ 100</span><em>" +
      esc(s.level) + "</em></div></div>");

    h.push('<div class="dims">');
    s.dims.forEach(function (d) {
      var pct = Math.round(d.score / d.max * 100);
      var cls = pct >= 75 ? "" : pct >= 55 ? "warn" : "bad";
      h.push('<div class="dim"><b>' + esc(d.name) + "<i>" + d.score + "/" + d.max +
        '</i></b><div class="bar"><i class="' + cls + '" style="width:' + pct + '%"></i></div></div>');
    });
    h.push("</div>");

    h.push('<div class="block"><h3>一、总体判断</h3><p class="prose">' + esc(r.summary) + "</p></div>");

    h.push('<div class="block"><h3>二、三重表征</h3><div class="rep-rows">');
    r.representation.items.forEach(function (it) {
      h.push('<div class="rep-row"><span class="nm">' + esc(it.name) + '</span><span class="hz">' +
        esc(it.hint) + '</span><span class="ct">' + it.count + ' 处</span><span class="lv ' +
        repClass(it.level) + '">' + esc(it.level) + "</span></div>");
    });
    h.push('</div><p class="note">' + esc(r.representation.comment) + "</p></div>");

    h.push('<div class="block"><h3>三、问题清单（' + r.issues.length + " 条）</h3><ol class=\"issues\">");
    r.issues.forEach(function (it) {
      h.push('<li class="issue"><div class="issue-top">' + badge(it.level) + "<b>" + esc(it.title) +
        "</b></div><p>" + esc(it.evidence) + "</p><p class=\"fix\">" + esc(it.fix) +
        '</p><div class="mv">' + esc(it.move) + "</div></li>");
    });
    h.push("</ol></div>");

    if (r.misconceptions && r.misconceptions.length) {
      h.push('<div class="block"><h3>四、学生可能这样想</h3><div class="mc-grid">');
      r.misconceptions.forEach(function (m) {
        h.push('<div class="mc"><q>' + esc(m.statement) + "</q><p>" + esc(m.why) +
          '</p><p class="p">追问：' + esc(m.probe) + "</p></div>");
      });
      h.push("</div></div>");
    }

    h.push('<div class="block"><h3>五、先改这三处</h3><div class="todo">');
    r.suggestions.forEach(function (t, i) {
      h.push("<div><i>" + (i + 1) + "</i><span><b>" + esc(t.title) + "</b>　" + esc(t.text) + "</span></div>");
    });
    h.push("</div></div>");

    if (r.commentary) {
      h.push('<div class="block"><h3>六、教研员点评</h3><p class="prose">' + esc(r.commentary) + "</p></div>");
    }

    h.push('<div class="block"><h3>' + (r.commentary ? "七" : "六") + "、参考依据</h3><div class=\"src\">");
    r.sources.forEach(function (x) {
      h.push("<span>" + esc(x.id) + "　" + esc(brief(x.title, 18)) + "　" + x.score.toFixed(2) + "</span>");
    });
    h.push("</div></div>");

    h.push('<div class="rp-foot"><span class="mode">' +
      (r.meta.mode === "online" ? "在线模型：" + esc(r.meta.model || "") + "（分数仍由量表给出）" : "离线规则引擎 · 无需联网") +
      '</span><span><button class="btn mini" id="copyBtn">复制</button> ' +
      '<button class="btn mini primary" id="exportBtn">导出 Markdown</button></span></div>');

    $("report").innerHTML = h.join("");
    $("empty").classList.add("hidden");
    $("preview").classList.add("hidden");
    $("report").classList.remove("hidden");

    $("exportBtn").onclick = function () {
      var blob = new Blob([state.last.markdown], { type: "text/markdown;charset=utf-8" });
      var a = document.createElement("a");
      a.href = URL.createObjectURL(blob);
      a.download = "诊断报告_" + (state.last.meta.topic || "未命名").replace(/[\\/:*?"<>|]/g, "") + ".md";
      a.click();
      setTimeout(function () { URL.revokeObjectURL(a.href); }, 1500);
      toast("已导出 Markdown，可直接粘进备课笔记");
    };
    $("copyBtn").onclick = function () {
      navigator.clipboard && navigator.clipboard.writeText(state.last.markdown);
      toast("报告已复制");
    };
    window.__ready = true;
  }

  function loading() {
    $("empty").classList.add("hidden");
    $("preview").classList.add("hidden");
    $("report").classList.remove("hidden");
    $("report").innerHTML = '<div class="loading"><div class="ring"></div>正在比对量表与知识库……</div>';
  }

  function run() {
    if (state.busy) return;
    var text = $("body").value.trim();
    if (!text) { toast("先把教学设计粘进来"); $("body").focus(); return; }
    state.busy = true;
    $("runBtn").disabled = true;
    $("runBtn").textContent = "诊断中……";
    loading();
    fetch("/api/diagnose", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        topic: $("topic").value.trim(),
        stage: $("stage").value,
        doc_type: $("docType").value,
        text: text,
        prompt_version: "v1.2"
      })
    })
      .then(function (res) { return res.json(); })
      .then(function (data) {
        if (data.error) { throw new Error(data.error); }
        render(data);
      })
      .catch(function (err) {
        $("report").classList.add("hidden");
        $("empty").classList.remove("hidden");
        toast("诊断失败：" + err.message);
      })
      .then(function () {
        state.busy = false;
        $("runBtn").disabled = false;
        $("runBtn").textContent = "开始诊断";
      });
  }

  function bind() {
    ["topic", "stage", "docType", "body"].forEach(function (id) {
      $(id).addEventListener("input", updateCounter);
      $(id).addEventListener("change", updateCounter);
    });
    $("runBtn").addEventListener("click", run);
    $("loadSample").addEventListener("click", function () {
      var item = state.samples.length
        ? state.samples[Math.floor(Math.random() * state.samples.length)]
        : null;
      if (!item) { toast("示例文件没找到"); return; }
      fill(item);
      toast("已载入示例：" + item.topic);
    });
  }

  function startup() {
    bind();
    updateCounter();
    var params = new URLSearchParams(location.search);
    var demo = params.get("demo");

    Promise.all([
      fetch("/api/meta").then(function (r) { return r.json(); }).catch(function () { return null; }),
      fetch("/api/samples").then(function (r) { return r.json(); }).catch(function () { return []; })
    ]).then(function (arr) {
      state.meta = arr[0];
      state.samples = arr[1] || [];
      if (state.meta) {
        $("modePill").textContent = state.meta.mode === "online"
          ? "在线模型 · " + (state.meta.model || "已连接")
          : "离线规则引擎";
        $("kbPill").textContent = "知识库 " + state.meta.kb + " 条 · 迷思 " + state.meta.mc + " 条";
      }
      if (demo) {
        var item = state.samples.filter(function (s) { return s.id === demo; })[0];
        if (item) {
          fill(item);
          if (params.get("auto") === "1") { run(); }
        }
      }
    });
  }

  document.addEventListener("DOMContentLoaded", startup);
})();
