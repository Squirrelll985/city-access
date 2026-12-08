/* ============================================================
   停车场管理系统 公共 JS
   使用原生 XMLHttpRequest / fetch 完成 Ajax，不依赖 jQuery
   ============================================================ */

/**
 * 统一 Ajax 请求，自动带上 X-Requested-With，后端据此返回 JSON 401。
 */
function ajax(url, options) {
    options = options || {};
    options.headers = Object.assign({
        'X-Requested-With': 'XMLHttpRequest'
    }, options.headers || {});

    return fetch(url, options).then(function (response) {
        if (response.status === 401) {
            window.location.href = '/login';
            throw new Error('登录已失效');
        }
        var contentType = response.headers.get('content-type') || '';
        if (contentType.indexOf('application/json') >= 0) {
            return response.json();
        }
        throw new Error('服务器返回格式异常');
    });
}

/**
 * 以 application/x-www-form-urlencoded 方式提交表单。
 */
function postForm(url, data, success, fail) {
    var body = new URLSearchParams();
    Object.keys(data).forEach(function (key) {
        if (data[key] !== null && data[key] !== undefined) {
            body.append(key, data[key]);
        }
    });

    ajax(url, {
        method: 'POST',
        headers: {
            'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8'
        },
        body: body.toString()
    }).then(function (result) {
        if (result.code === 0) {
            toast(result.msg || '操作成功', 'success');
            if (success) {
                success(result);
            }
        } else {
            toast(result.msg || '操作失败', 'error');
            if (fail) {
                fail(result);
            }
        }
    }).catch(function (error) {
        if (error.message !== '登录已失效') {
            toast(error.message || '网络异常', 'error');
        }
        if (fail) {
            fail(error);
        }
    });
}

/**
 * GET JSON。
 */
function getJson(url, success, fail) {
    ajax(url, {method: 'GET'}).then(function (result) {
        if (result.code === 0) {
            success(result.data, result);
        } else {
            toast(result.msg || '加载失败', 'error');
            if (fail) {
                fail(result);
            }
        }
    }).catch(function (error) {
        if (error.message !== '登录已失效') {
            toast(error.message || '网络异常', 'error');
        }
    });
}

/**
 * 表单转对象。
 */
function formToObject(form) {
    var data = {};
    var formData = new FormData(form);
    formData.forEach(function (value, key) {
        data[key] = value;
    });
    return data;
}

/**
 * 轻提示。
 */
function toast(message, type) {
    var old = document.querySelector('.toast');
    if (old) {
        old.remove();
    }
    var div = document.createElement('div');
    div.className = 'toast ' + (type || '') + ' show';
    div.textContent = message;
    document.body.appendChild(div);
    setTimeout(function () {
        div.classList.remove('show');
        setTimeout(function () {
            div.remove();
        }, 300);
    }, 2200);
}

/**
 * 删除确认。
 */
function confirmAction(message, callback) {
    if (window.confirm(message)) {
        callback();
    }
}

/**
 * 刷新验证码。
 */
function refreshCaptcha(imgId) {
    var img = document.getElementById(imgId || 'captchaImg');
    if (img) {
        img.src = '/captcha?t=' + new Date().getTime();
    }
}

/**
 * 收集表格中选中的复选框值。
 */
function checkedIds(name) {
    var ids = [];
    document.querySelectorAll('input[name="' + name + '"]:checked').forEach(function (item) {
        ids.push(item.value);
    });
    return ids;
}

/**
 * 全选/取消全选。
 */
function toggleAll(source, name) {
    document.querySelectorAll('input[name="' + name + '"]').forEach(function (item) {
        item.checked = source.checked;
    });
}
