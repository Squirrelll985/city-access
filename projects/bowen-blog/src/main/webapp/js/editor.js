/* 富文本编辑器初始化：基于第三方组件 wangEditor 5，内容同步到隐藏的 textarea */
(function () {
    var textarea = document.getElementById('articleContent');
    var container = document.getElementById('editor-container');
    var toolbar = document.getElementById('toolbar-container');
    if (!textarea || !container || !window.wangEditor) {
        return;
    }

    var initialHtml = textarea.value && textarea.value.trim() ? textarea.value : '<p><br></p>';
    var editorConfig = {
        placeholder: '在这里撰写文章内容，可使用标题、列表、引用、链接等格式……',
        onChange: function (editor) {
            textarea.value = editor.getHtml();
        }
    };

    var editor = window.wangEditor.createEditor({
        selector: '#editor-container',
        html: initialHtml,
        config: editorConfig,
        mode: 'default'
    });

    window.wangEditor.createToolbar({
        editor: editor,
        selector: '#toolbar-container',
        mode: 'default',
        config: {
            excludeKeys: ['group-image', 'group-video', 'insertTable', 'codeBlock', 'fullScreen']
        }
    });

    textarea.style.display = 'none';
    container.style.display = 'block';
    toolbar.style.display = 'block';

    // 提交前确保内容已同步
    var form = textarea.form;
    if (form) {
        form.addEventListener('submit', function () {
            textarea.value = editor.getHtml();
        });
    }
})();
