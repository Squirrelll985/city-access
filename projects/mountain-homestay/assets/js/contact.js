/* =========================================================
   云栖山舍 · contact 页面脚本（外部 JavaScript）
   配合教材项目 6 / 7 的 JavaScript、对象、事件知识
   ========================================================= */

/* 联系页外部 JavaScript：FAQ 手风琴 + 留言校验 */
(function () {
      var questions = document.querySelectorAll(".faq-question");

      questions.forEach(function (question) {
        question.addEventListener("click", function () {
          var item = question.closest(".faq-item");
          var answer = item.querySelector(".faq-answer");
          var isOpen = item.classList.contains("is-open");

          document.querySelectorAll(".faq-item").forEach(function (other) {
            other.classList.remove("is-open");
            other.querySelector(".faq-question").setAttribute("aria-expanded", "false");
            other.querySelector(".faq-answer").style.maxHeight = null;
          });

          if (!isOpen) {
            item.classList.add("is-open");
            question.setAttribute("aria-expanded", "true");
            answer.style.maxHeight = answer.scrollHeight + "px";
          }
        });
      });

      var form = document.getElementById("contactForm");
      var name = document.getElementById("contactName");
      var phone = document.getElementById("contactPhone");
      var message = document.getElementById("contactMessage");
      var status = document.getElementById("contactStatus");

      function showError(field, errorId, text) {
        field.setAttribute("aria-invalid", "true");
        var error = document.getElementById(errorId);
        error.textContent = text;
        error.classList.add("is-visible");
      }

      function clearError(field, errorId) {
        field.removeAttribute("aria-invalid");
        document.getElementById(errorId).classList.remove("is-visible");
      }

      form.addEventListener("submit", function (event) {
        event.preventDefault();
        status.classList.remove("is-success");
        status.textContent = "";
        var valid = true;

        clearError(name, "contactNameError");
        clearError(phone, "contactPhoneError");
        clearError(message, "contactMessageError");

        if (name.value.trim().length < 2) {
          showError(name, "contactNameError", "请填写至少 2 个字的姓名");
          valid = false;
        }
        if (!/^1[3-9]\d{9}$/.test(phone.value.trim())) {
          showError(phone, "contactPhoneError", "请填写 11 位有效手机号码");
          valid = false;
        }
        if (message.value.trim().length < 5) {
          showError(message, "contactMessageError", "请至少填写 5 个字");
          valid = false;
        }

        if (!valid) {
          var invalid = form.querySelector('[aria-invalid="true"]');
          if (invalid) invalid.focus();
          return;
        }

        status.classList.add("is-success");
        status.textContent = "留言已收到，管家会在 24 小时内回复。";
        form.reset();
      });
    })();
