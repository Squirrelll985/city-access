/* =========================================================
   云栖山舍 · booking 页面脚本（外部 JavaScript）
   配合教材项目 6 / 7 的 JavaScript、对象、事件知识
   ========================================================= */

/* 预订页外部 JavaScript：日期校验、实时计价与提交弹层 */
(function () {
      var form = document.getElementById("bookingForm");
      var checkin = document.getElementById("checkin");
      var checkout = document.getElementById("checkout");
      var roomType = document.getElementById("roomType");
      var adults = document.getElementById("adults");
      var children = document.getElementById("children");
      var guestName = document.getElementById("guestName");
      var phone = document.getElementById("phone");
      var email = document.getElementById("email");
      var agree = document.getElementById("agree");
      var addDinner = document.getElementById("addDinner");
      var addTea = document.getElementById("addTea");
      var addShuttle = document.getElementById("addShuttle");
      var formStatus = document.getElementById("formStatus");
      var modal = document.getElementById("successModal");
      var modalClose = document.getElementById("modalClose");

      function toISO(date) {
        var y = date.getFullYear();
        var m = String(date.getMonth() + 1).padStart(2, "0");
        var d = String(date.getDate()).padStart(2, "0");
        return y + "-" + m + "-" + d;
      }

      function parseDate(value) {
        if (!value) return null;
        var parts = value.split("-");
        return new Date(Number(parts[0]), Number(parts[1]) - 1, Number(parts[2]));
      }

      function formatDate(value) {
        if (!value) return "—";
        var parts = value.split("-");
        return Number(parts[1]) + "月" + Number(parts[2]) + "日";
      }

      function getNights() {
        var start = parseDate(checkin.value);
        var end = parseDate(checkout.value);
        if (!start || !end || end <= start) return 0;
        return Math.round((end - start) / 86400000);
      }

      function getRoom() {
        var option = roomType.options[roomType.selectedIndex];
        if (!option || !option.value) return { name: "未选择", price: 0 };
        return {
          name: option.getAttribute("data-name"),
          price: Number(option.getAttribute("data-price"))
        };
      }

      function updateSummary() {
        var nights = getNights();
        var room = getRoom();
        var people = Number(adults.value);
        var addons = 0;

        if (addDinner.checked) addons += 268 * people;
        if (addTea.checked) addons += 128 * people;
        if (addShuttle.checked) addons += 120;

        var roomTotal = room.price * nights;
        var total = roomTotal + addons;

        document.getElementById("summaryCheckin").textContent = formatDate(checkin.value);
        document.getElementById("summaryCheckout").textContent = formatDate(checkout.value);
        document.getElementById("summaryRoom").textContent = room.name;
        document.getElementById("summaryNights").textContent = nights;
        document.getElementById("summaryRoomTotal").textContent = roomTotal.toLocaleString("zh-CN");
        document.getElementById("summaryAddons").textContent = addons.toLocaleString("zh-CN");
        document.getElementById("summaryTotal").textContent = total.toLocaleString("zh-CN");
      }

      function setDefaultDates() {
        var today = new Date();
        var start = new Date(today.getTime() + 7 * 86400000);
        var end = new Date(today.getTime() + 9 * 86400000);
        checkin.min = toISO(today);
        checkin.value = toISO(start);
        checkout.min = toISO(start);
        checkout.value = toISO(end);
      }

      function showError(id, message) {
        var field = document.getElementById(id);
        field.setAttribute("aria-invalid", "true");
        var error = document.getElementById(id + "Error");
        if (error) {
          error.textContent = message;
          error.classList.add("is-visible");
        }
      }

      function clearError(id) {
        var field = document.getElementById(id);
        field.removeAttribute("aria-invalid");
        var error = document.getElementById(id + "Error");
        if (error) error.classList.remove("is-visible");
      }

      function validate() {
        var valid = true;
        var today = new Date();
        today.setHours(0, 0, 0, 0);
        var start = parseDate(checkin.value);
        var end = parseDate(checkout.value);

        ["checkin", "checkout", "roomType", "guestName", "phone", "email"].forEach(clearError);
        document.getElementById("agreeError").classList.remove("is-visible");

        if (!start) {
          showError("checkin", "请选择入住日期");
          valid = false;
        } else if (start < today) {
          showError("checkin", "入住日期不能早于今天");
          valid = false;
        }

        if (!end) {
          showError("checkout", "请选择离店日期");
          valid = false;
        } else if (start && end <= start) {
          showError("checkout", "离店日期需晚于入住日期");
          valid = false;
        }

        if (!roomType.value) {
          showError("roomType", "请选择房型");
          valid = false;
        }

        if (guestName.value.trim().length < 2) {
          showError("guestName", "请填写至少 2 个字的姓名");
          valid = false;
        }

        if (!/^1[3-9]\d{9}$/.test(phone.value.trim())) {
          showError("phone", "请填写 11 位有效手机号码");
          valid = false;
        }

        if (email.value.trim() && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.value.trim())) {
          showError("email", "邮箱格式不正确");
          valid = false;
        }

        if (!agree.checked) {
          document.getElementById("agreeError").classList.add("is-visible");
          valid = false;
        }

        return valid;
      }

      roomType.addEventListener("change", function () {
        if (roomType.value) clearError("roomType");
        updateSummary();
      });

      checkin.addEventListener("change", function () {
        if (!checkin.value) {
          updateSummary();
          return;
        }
        var start = parseDate(checkin.value);
        var end = parseDate(checkout.value);
        if (!end || end <= start) {
          checkout.value = toISO(new Date(start.getTime() + 2 * 86400000));
        }
        checkout.min = checkin.value;
        updateSummary();
      });

      [checkout, adults, children, addDinner, addTea, addShuttle].forEach(function (field) {
        field.addEventListener("change", function () {
          if (field === checkout && checkout.value) clearError("checkout");
          updateSummary();
        });
      });

      form.addEventListener("input", updateSummary);

      form.addEventListener("submit", function (event) {
        event.preventDefault();
        formStatus.classList.remove("is-success");
        formStatus.textContent = "";

        if (!validate()) {
          formStatus.textContent = "请检查标记的字段后再提交。";
          var invalid = form.querySelector('[aria-invalid="true"]');
          if (invalid) invalid.focus();
          return;
        }

        var nights = getNights();
        var room = getRoom();
        var total = Number(document.getElementById("summaryTotal").textContent.replace(/,/g, ""));
        var code = "YQ" + toISO(new Date()).replace(/-/g, "").slice(2) + String(Math.floor(Math.random() * 9000) + 1000);

        document.getElementById("bookingCode").textContent = code;
        document.getElementById("modalSummary").textContent = formatDate(checkin.value) + " — " + formatDate(checkout.value) + " · " + room.name + " · " + nights + " 晚，预估 ¥" + total.toLocaleString("zh-CN") + "。我们会在两小时内与你电话确认。";
        modal.classList.add("is-open");
        modal.setAttribute("aria-hidden", "false");
        document.body.classList.add("no-scroll");
        modalClose.focus();
        formStatus.classList.add("is-success");
        formStatus.textContent = "预订申请已提交";
      });

      function closeModal() {
        modal.classList.remove("is-open");
        modal.setAttribute("aria-hidden", "true");
        document.body.classList.remove("no-scroll");
      }

      modalClose.addEventListener("click", closeModal);
      modal.addEventListener("click", function (event) {
        if (event.target === modal) closeModal();
      });
      document.addEventListener("keydown", function (event) {
        if (event.key === "Escape" && modal.classList.contains("is-open")) closeModal();
      });

      setDefaultDates();
      var params = new URLSearchParams(window.location.search);
      var preselected = params.get("room");

      function isValidDateString(value) {
        return /^\d{4}-\d{2}-\d{2}$/.test(value || "") && Boolean(parseDate(value));
      }

      if (isValidDateString(params.get("checkin"))) {
        checkin.value = params.get("checkin");
      }
      if (isValidDateString(params.get("checkout")) && parseDate(params.get("checkout")) > parseDate(checkin.value)) {
        checkout.value = params.get("checkout");
      }
      checkout.min = checkin.value;

      var queryGuests = Number(params.get("guests"));
      if (queryGuests >= 1 && queryGuests <= 4) {
        adults.value = String(queryGuests);
      }

      if (preselected && roomType.querySelector('option[value="' + preselected + '"]')) {
        roomType.value = preselected;
      } else {
        roomType.value = "cloud";
      }
      updateSummary();
    })();
