/* 后台交互：富文本编辑器、封面图上传预览、删除确认 */
(function () {
    'use strict';

    /* ------------------------------------------------------------------
     * 富文本编辑器
     * 采用 contenteditable + execCommand 实现，提交前把 HTML 同步到隐藏域。
     * ------------------------------------------------------------------ */
    function initEditor(root) {
        var body = root.querySelector('.editor-body');
        var input = document.getElementById(root.getAttribute('data-input'));
        var counter = root.querySelector('.editor-foot span');
        if (!body || !input) { return; }

        function sync() {
            input.value = body.innerHTML;
            if (counter) {
                var text = body.innerText.replace(/\s+/g, '');
                counter.textContent = '字数：' + text.length;
            }
        }

        Array.prototype.forEach.call(root.querySelectorAll('[data-cmd]'), function (btn) {
            btn.addEventListener('click', function (e) {
                e.preventDefault();
                var cmd = btn.getAttribute('data-cmd');
                var value = btn.getAttribute('data-value') || null;
                body.focus();
                if (cmd === 'createLink') {
                    value = window.prompt('请输入链接地址', 'https://');
                    if (!value) { return; }
                }
                if (cmd === 'formatBlock' && value === 'p') {
                    document.execCommand('formatBlock', false, 'p');
                } else {
                    document.execCommand(cmd, false, value);
                }
                sync();
            });
        });

        var imageBtn = root.querySelector('[data-action="image"]');
        var fileInput = root.querySelector('.editor-file');
        if (imageBtn && fileInput) {
            imageBtn.addEventListener('click', function (e) {
                e.preventDefault();
                fileInput.click();
            });
            fileInput.addEventListener('change', function () {
                if (!fileInput.files.length) { return; }
                var form = new FormData();
                form.append('image', fileInput.files[0]);
                var token = document.querySelector('meta[name="csrf-token"]');
                fetch(root.getAttribute('data-upload'), {
                    method: 'POST',
                    body: form,
                    headers: token ? { 'X-CSRF-Token': token.getAttribute('content') } : {}
                }).then(function (r) { return r.json(); }).then(function (data) {
                    if (data.url) {
                        body.focus();
                        document.execCommand('insertHTML', false, '<p><img src="' + data.url + '" alt=""></p>');
                        sync();
                    } else {
                        window.alert(data.message || '图片上传失败');
                    }
                }).catch(function () {
                    window.alert('图片上传失败，请检查网络或文件格式');
                });
                fileInput.value = '';
            });
        }

        var sourceBtn = root.querySelector('[data-action="source"]');
        var sourceArea = root.querySelector('.editor-source');
        var sourceOn = false;
        if (sourceBtn && sourceArea) {
            sourceBtn.addEventListener('click', function (e) {
                e.preventDefault();
                sourceOn = !sourceOn;
                if (sourceOn) {
                    sourceArea.value = body.innerHTML;
                    sourceArea.style.display = 'block';
                    body.style.display = 'none';
                    sourceBtn.classList.add('on');
                } else {
                    body.innerHTML = sourceArea.value;
                    sourceArea.style.display = 'none';
                    body.style.display = '';
                    sourceBtn.classList.remove('on');
                }
                sync();
            });
            sourceArea.addEventListener('input', function () { input.value = sourceArea.value; });
        }

        body.addEventListener('input', sync);
        var form = input.form;
        if (form) {
            form.addEventListener('submit', function () {
                if (sourceOn && sourceArea) { body.innerHTML = sourceArea.value; }
                sync();
            });
        }
        sync();
    }

    Array.prototype.forEach.call(document.querySelectorAll('.editor'), initEditor);

    /* ------------------------------------------------------------------
     * 封面图本地预览
     * ------------------------------------------------------------------ */
    var coverInput = document.querySelector('input[name="cover_file"]');
    var coverPreview = document.querySelector('.thumb-preview img');
    if (coverInput && coverPreview) {
        coverInput.addEventListener('change', function () {
            if (!coverInput.files.length) { return; }
            coverPreview.src = URL.createObjectURL(coverInput.files[0]);
            coverPreview.style.display = 'block';
        });
    }

    /* ------------------------------------------------------------------
     * 危险操作二次确认
     * ------------------------------------------------------------------ */
    Array.prototype.forEach.call(document.querySelectorAll('[data-confirm]'), function (el) {
        el.addEventListener('click', function (e) {
            if (!window.confirm(el.getAttribute('data-confirm'))) {
                e.preventDefault();
            }
        });
    });

    /* 表格内删除表单改为原生确认 */
    Array.prototype.forEach.call(document.querySelectorAll('form[data-confirm]'), function (form) {
        form.addEventListener('submit', function (e) {
            if (!window.confirm(form.getAttribute('data-confirm'))) {
                e.preventDefault();
            }
        });
    });
})();
