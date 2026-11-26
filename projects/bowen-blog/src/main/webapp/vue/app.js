/* 博文轩管理端：Vue 3 + fetch 调用后端 JSON 接口 */
(function () {
    var ctx = location.pathname.substring(0, location.pathname.indexOf('/vue/'));

    function post(url, data) {
        return fetch(url, {
            method: 'POST',
            credentials: 'same-origin',
            headers: {'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8'},
            body: new URLSearchParams(data).toString()
        }).then(function (response) {
            return response.json();
        });
    }

    function get(url) {
        return fetch(url, {credentials: 'same-origin'}).then(function (response) {
            return response.json();
        });
    }

    Vue.createApp({
        setup: function () {
            var user = Vue.ref(null);
            var users = Vue.ref([]);
            var total = Vue.ref(0);
            var pageNo = Vue.ref(1);
            var pageSize = Vue.ref(10);
            var keyword = Vue.ref('');
            var loading = Vue.ref(false);
            var error = Vue.ref('');
            var formError = Vue.ref('');
            var showAdd = Vue.ref(false);
            var captchaUrl = Vue.ref(ctx + '/login?action=captcha&t=' + Date.now());
            var form = Vue.reactive({username: '', password: '', captcha: ''});
            var newUser = Vue.reactive({
                username: '', password: '', realName: '', sex: '男', birthday: '',
                phone: '', email: '', wechat: '', description: '', role: 'USER'
            });

            function refreshCaptcha() {
                captchaUrl.value = ctx + '/login?action=captcha&t=' + Date.now();
            }

            function login() {
                error.value = '';
                if (!form.username || !form.password || form.captcha.length !== 4) {
                    error.value = '请填写登录名、密码和4位验证码';
                    return;
                }
                loading.value = true;
                post(ctx + '/login?format=json', form).then(function (result) {
                    loading.value = false;
                    refreshCaptcha();
                    if (result.code === 0) {
                        user.value = result.data;
                        form.password = '';
                        form.captcha = '';
                        if (result.data.role === 'ADMIN') {
                            loadUsers(1);
                        }
                    } else {
                        error.value = result.msg;
                    }
                }).catch(function () {
                    loading.value = false;
                    error.value = '网络异常，请稍后重试';
                    refreshCaptcha();
                });
            }

            function logout() {
                location.href = ctx + '/login?action=logout';
            }

            function loadUsers(page) {
                if (!page) {
                    page = 1;
                }
                get(ctx + '/adminUser?format=json&action=list&pageNo=' + page
                    + '&keyword=' + encodeURIComponent(keyword.value)).then(function (result) {
                    if (result.code === 0) {
                        users.value = result.data.list;
                        total.value = result.data.total;
                        pageNo.value = result.data.pageNo;
                        pageSize.value = result.data.pageSize;
                    }
                });
            }

            function openAdd() {
                showAdd.value = true;
                formError.value = '';
            }

            function addUser() {
                formError.value = '';
                post(ctx + '/adminUser?format=json&action=add', newUser).then(function (result) {
                    if (result.code === 0) {
                        showAdd.value = false;
                        Object.assign(newUser, {
                            username: '', password: '', realName: '', sex: '男', birthday: '',
                            phone: '', email: '', wechat: '', description: '', role: 'USER'
                        });
                        loadUsers(1);
                    } else {
                        formError.value = result.msg;
                    }
                });
            }

            function toggleStatus(item) {
                if (item.id === user.value.id && item.status === 1) {
                    return;
                }
                if (!window.confirm('确定要' + (item.status === 1 ? '禁用' : '启用') + '该用户吗？')) {
                    return;
                }
                post(ctx + '/adminUser?format=json&action=status', {
                    id: item.id,
                    status: item.status === 1 ? 0 : 1
                }).then(function (result) {
                    if (result.code === 0) {
                        loadUsers(pageNo.value);
                    } else {
                        window.alert(result.msg);
                    }
                });
            }

            // 已登录时直接进入管理界面
            get(ctx + '/login?action=current').then(function (result) {
                if (result.code === 0 && result.data) {
                    user.value = result.data;
                    if (result.data.role === 'ADMIN') {
                        loadUsers(1);
                    }
                }
            }).catch(function () {
                // 未登录时保持登录界面
            });

            return {
                user: user, users: users, total: total, pageNo: pageNo, pageSize: pageSize,
                keyword: keyword, loading: loading, error: error, formError: formError,
                showAdd: showAdd, captchaUrl: captchaUrl, form: form, newUser: newUser,
                login: login, logout: logout, loadUsers: loadUsers, openAdd: openAdd,
                addUser: addUser, toggleStatus: toggleStatus, refreshCaptcha: refreshCaptcha
            };
        }
    }).mount('#app');
})();
