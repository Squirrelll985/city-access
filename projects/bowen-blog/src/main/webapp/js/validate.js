/* 前端表单校验：与后端校验规则保持一致，提交前给出即时提示 */
(function () {
    var USERNAME = /^[A-Za-z0-9_]{3,20}$/;
    var PASSWORD = /^\S{6,20}$/;
    var REAL_NAME = /^[\u4e00-\u9fa5A-Za-z·]{2,20}$/;
    var PHONE = /^1[3-9]\d{9}$/;
    var EMAIL = /^[\w.+-]+@[\w-]+(\.[\w-]+)+$/;
    var WECHAT = /^[A-Za-z][A-Za-z0-9_-]{4,19}$/;

    function getErrorBox(input) {
        var box = input.parentNode.querySelector('.field-error');
        if (!box) {
            box = document.createElement('span');
            box.className = 'field-error';
            input.parentNode.appendChild(box);
        }
        return box;
    }

    function showError(input, message) {
        if (!input) {
            return false;
        }
        getErrorBox(input).textContent = message;
        input.style.borderColor = '#d64545';
        return false;
    }

    function clearError(input) {
        if (!input) {
            return;
        }
        var box = input.parentNode.querySelector('.field-error');
        if (box) {
            box.textContent = '';
        }
        input.style.borderColor = '';
    }

    function clearFormErrors(form) {
        var inputs = form.querySelectorAll('input, select, textarea');
        for (var i = 0; i < inputs.length; i++) {
            clearError(inputs[i]);
        }
        var boxes = form.querySelectorAll('.field-error');
        for (var j = 0; j < boxes.length; j++) {
            boxes[j].textContent = '';
        }
    }

    function value(form, name) {
        var el = form.elements[name];
        return el && el.value ? el.value.trim() : '';
    }

    function checkRequired(form, name, message) {
        var el = form.elements[name];
        if (!el) {
            return true;
        }
        if (!el.value || !el.value.trim()) {
            return showError(el, message);
        }
        clearError(el);
        return true;
    }

    function checkPattern(form, name, pattern, message) {
        var el = form.elements[name];
        if (!el) {
            return true;
        }
        var text = (el.value || '').trim();
        if (!pattern.test(text)) {
            return showError(el, message);
        }
        clearError(el);
        return true;
    }

    function checkProfile(form) {
        var valid = true;
        if (!checkRequired(form, 'realName', '请输入姓名')) {
            valid = false;
        } else if (!checkPattern(form, 'realName', REAL_NAME, '姓名需为2-20位中文或字母')) {
            valid = false;
        }
        if (!checkRequired(form, 'sex', '请选择性别')) {
            valid = false;
        }
        if (!checkRequired(form, 'birthday', '请选择出生日期')) {
            valid = false;
        }
        if (!checkPattern(form, 'phone', PHONE, '请输入正确的11位手机号码')) {
            valid = false;
        }
        if (!checkPattern(form, 'email', EMAIL, '请输入正确的电子邮箱')) {
            valid = false;
        }
        var wechat = form.elements['wechat'];
        if (wechat && wechat.value.trim() && !WECHAT.test(wechat.value.trim())) {
            valid = showError(wechat, '微信号需以字母开头，长度5-20位') && valid;
        } else {
            clearError(wechat);
        }
        if (!checkRequired(form, 'description', '请填写个人描述')) {
            valid = false;
        }
        var description = form.elements['description'];
        if (description && description.value.trim().length > 200) {
            valid = showError(description, '个人描述不能超过200字') && valid;
        }
        return valid;
    }

    // 登录表单
    var loginForm = document.getElementById('loginForm');
    if (loginForm) {
        loginForm.addEventListener('submit', function () {
            clearFormErrors(loginForm);
            var valid = true;
            if (!checkRequired(loginForm, 'username', '请输入登录名')) {
                valid = false;
            }
            if (!checkRequired(loginForm, 'password', '请输入密码')) {
                valid = false;
            }
            var captcha = loginForm.elements['captcha'];
            if (captcha && captcha.value.trim().length !== 4) {
                valid = showError(captcha, '请输入4位验证码') && valid;
            }
            return valid;
        });
    }

    // 注册表单
    var registerForm = document.getElementById('registerForm');
    if (registerForm) {
        registerForm.addEventListener('submit', function () {
            clearFormErrors(registerForm);
            var valid = true;
            if (!checkPattern(registerForm, 'username', USERNAME, '登录名需为3-20位字母、数字或下划线')) {
                valid = false;
            }
            if (!checkPattern(registerForm, 'password', PASSWORD, '密码需为6-20位且不能包含空格')) {
                valid = false;
            }
            var password = registerForm.elements['password'];
            var confirm = registerForm.elements['confirmPassword'];
            if (confirm && password && confirm.value !== password.value) {
                valid = showError(confirm, '两次输入的密码不一致') && valid;
            } else {
                clearError(confirm);
            }
            if (!checkProfile(registerForm)) {
                valid = false;
            }
            return valid;
        });
    }

    // 个人资料表单
    var profileForm = document.getElementById('profileForm');
    if (profileForm) {
        profileForm.addEventListener('submit', function () {
            clearFormErrors(profileForm);
            return checkProfile(profileForm);
        });
    }

    // 修改密码表单
    var pwdForm = document.getElementById('pwdForm');
    if (pwdForm) {
        pwdForm.addEventListener('submit', function () {
            clearFormErrors(pwdForm);
            var valid = true;
            if (!checkRequired(pwdForm, 'oldPassword', '请输入原密码')) {
                valid = false;
            }
            if (!checkPattern(pwdForm, 'newPassword', PASSWORD, '新密码需为6-20位且不能包含空格')) {
                valid = false;
            }
            var newPassword = pwdForm.elements['newPassword'];
            var confirm = pwdForm.elements['confirmPassword'];
            if (confirm && newPassword && confirm.value !== newPassword.value) {
                valid = showError(confirm, '两次输入的新密码不一致') && valid;
            }
            if (newPassword && pwdForm.elements['oldPassword']
                    && newPassword.value && newPassword.value === pwdForm.elements['oldPassword'].value) {
                valid = showError(newPassword, '新密码不能与原密码相同') && valid;
            }
            return valid;
        });
    }

    // 发表 / 修改文章
    var articleForm = document.getElementById('articleForm');
    if (articleForm) {
        articleForm.addEventListener('submit', function () {
            clearFormErrors(articleForm);
            var valid = true;
            if (!checkRequired(articleForm, 'title', '请输入文章标题')) {
                valid = false;
            }
            var title = articleForm.elements['title'];
            if (title && title.value.trim().length > 100) {
                valid = showError(title, '文章标题不能超过100个字符') && valid;
            }
            if (!checkRequired(articleForm, 'typeId', '请选择文章类型')) {
                valid = false;
            }
            var content = articleForm.elements['content'];
            var plain = content ? content.value.replace(/<[^>]+>/g, '').replace(/&nbsp;/g, ' ').trim() : '';
            if (!plain) {
                valid = showError(content, '请输入文章内容') && valid;
            }
            return valid;
        });
    }

    // 文章类型表单
    var typeForm = document.getElementById('typeForm');
    if (typeForm) {
        typeForm.addEventListener('submit', function () {
            clearFormErrors(typeForm);
            var valid = true;
            if (!checkRequired(typeForm, 'name', '请输入类型名称')) {
                valid = false;
            }
            var name = typeForm.elements['name'];
            if (name && name.value.trim().length > 20) {
                valid = showError(name, '类型名称不能超过20个字符') && valid;
            }
            if (name && name.value.indexOf('<') >= 0) {
                valid = showError(name, '类型名称不能包含尖括号') && valid;
            }
            return valid;
        });
    }

    // 管理员新增 / 编辑用户
    var adminForm = document.getElementById('adminUserForm');
    if (adminForm) {
        adminForm.addEventListener('submit', function () {
            clearFormErrors(adminForm);
            var valid = true;
            var isAdd = adminForm.elements['action'].value === 'add';
            if (isAdd && !checkPattern(adminForm, 'username', USERNAME, '登录名需为3-20位字母、数字或下划线')) {
                valid = false;
            }
            if (isAdd && !checkPattern(adminForm, 'password', PASSWORD, '密码需为6-20位且不能包含空格')) {
                valid = false;
            }
            if (!checkProfile(adminForm)) {
                valid = false;
            }
            return valid;
        });
    }

    // 管理员重置密码
    var resetForms = document.querySelectorAll('.reset-pwd-form');
    for (var i = 0; i < resetForms.length; i++) {
        resetForms[i].addEventListener('submit', function () {
            var input = this.querySelector('input[name="newPassword"]');
            if (!PASSWORD.test(input.value.trim())) {
                window.alert('新密码需为6-20位且不能包含空格');
                input.focus();
                return false;
            }
            return window.confirm('确定要重置该用户的密码吗？');
        });
    }
})();
