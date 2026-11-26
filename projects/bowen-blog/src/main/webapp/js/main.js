/* 公共交互脚本：删除确认、评论回复展开、验证码刷新、头像预览 */
document.addEventListener('DOMContentLoaded', function () {
    // 危险操作二次确认
    var confirmTargets = document.querySelectorAll('[data-confirm]');
    for (var i = 0; i < confirmTargets.length; i++) {
        confirmTargets[i].addEventListener('click', function (event) {
            var message = this.getAttribute('data-confirm');
            if (message && !window.confirm(message)) {
                event.preventDefault();
            }
        });
    }

    // 评论回复框展开与收起
    var replyToggles = document.querySelectorAll('[data-reply-toggle]');
    for (var j = 0; j < replyToggles.length; j++) {
        replyToggles[j].addEventListener('click', function () {
            var targetId = this.getAttribute('data-reply-toggle');
            var form = document.getElementById(targetId);
            if (form) {
                form.classList.toggle('open');
                var textarea = form.querySelector('textarea');
                if (form.classList.contains('open') && textarea) {
                    textarea.focus();
                }
            }
        });
    }

    // 验证码点击刷新
    var captcha = document.getElementById('captchaImg');
    if (captcha) {
        captcha.addEventListener('click', function () {
            this.src = this.getAttribute('data-src') + '?t=' + new Date().getTime();
        });
    }

    // 头像选择后本地预览
    var avatarInput = document.getElementById('avatarFile');
    var avatarPreview = document.getElementById('avatarPreview');
    if (avatarInput && avatarPreview) {
        avatarInput.addEventListener('change', function () {
            var file = this.files && this.files[0];
            if (!file) {
                return;
            }
            if (file.size > 2 * 1024 * 1024) {
                window.alert('图片不能超过 2MB');
                this.value = '';
                return;
            }
            var reader = new FileReader();
            reader.onload = function (event) {
                avatarPreview.innerHTML = '<img src="' + event.target.result + '" alt="头像预览" style="width:100%;height:100%;object-fit:cover;">';
            };
            reader.readAsDataURL(file);
        });
    }
});
