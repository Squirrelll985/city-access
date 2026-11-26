/* 通用脚本：接口调用、提示、数字格式化与图表初始化 */
(function (global) {
    'use strict';

    function toast(message, type) {
        var box = document.getElementById('toastBox');
        if (!box) {
            return;
        }
        var item = document.createElement('div');
        item.className = 'toast-item ' + (type || '');
        item.textContent = message;
        box.appendChild(item);
        setTimeout(function () {
            item.style.opacity = '0';
            setTimeout(function () {
                box.removeChild(item);
            }, 200);
        }, 2200);
    }

    function request(url, options) {
        return fetch(url, options || {}).then(function (resp) {
            if (resp.status === 401) {
                location.href = '/login';
                return null;
            }
            return resp.json();
        }).then(function (json) {
            if (json && json.code && json.code !== 200) {
                toast(json.msg || '操作失败', 'err');
                return null;
            }
            return json;
        }).catch(function () {
            toast('网络异常，请稍后重试', 'err');
            return null;
        });
    }

    function get(url) {
        return request(url).then(function (json) {
            return json ? json.data : null;
        });
    }

    function post(url, data) {
        var body = new URLSearchParams();
        if (data) {
            Object.keys(data).forEach(function (k) {
                if (data[k] !== undefined && data[k] !== null) {
                    body.append(k, data[k]);
                }
            });
        }
        return request(url, {
            method: 'POST',
            headers: {'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8'},
            body: body
        });
    }

    function money(v) {
        var n = Number(v || 0);
        return n.toLocaleString('zh-CN', {minimumFractionDigits: 2, maximumFractionDigits: 2});
    }

    function integer(v) {
        return Number(v || 0).toLocaleString('zh-CN');
    }

    function percent(v, digits) {
        var n = Number(v || 0);
        return n.toFixed(digits === undefined ? 1 : digits) + '%';
    }

    function chart(id, option) {
        var el = document.getElementById(id);
        if (!el || !global.echarts) {
            return null;
        }
        var instance = global.echarts.init(el);
        instance.setOption(option);
        global.addEventListener('resize', function () {
            instance.resize();
        });
        return instance;
    }

    global.App = {
        get: get,
        post: post,
        toast: toast,
        money: money,
        integer: integer,
        percent: percent,
        chart: chart
    };
}(window));
