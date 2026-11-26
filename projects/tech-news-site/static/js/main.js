/* 前台交互：首页轮播 */
(function () {
    var slides = document.querySelectorAll('.slides .slide');
    if (!slides.length) { return; }
    var dots = document.querySelectorAll('.slides .dots i');
    var index = 0;
    var timer = null;

    function show(n) {
        index = (n + slides.length) % slides.length;
        for (var i = 0; i < slides.length; i++) {
            slides[i].classList.toggle('on', i === index);
            if (dots[i]) { dots[i].classList.toggle('on', i === index); }
        }
    }

    function start() {
        timer = setInterval(function () { show(index + 1); }, 6000);
    }

    for (var i = 0; i < dots.length; i++) {
        (function (i) {
            dots[i].addEventListener('click', function () { show(i); restart(); });
        })(i);
    }

    function restart() {
        clearInterval(timer);
        start();
    }

    show(0);
    start();

    var box = document.querySelector('.slides');
    if (box) {
        box.addEventListener('mouseenter', function () { clearInterval(timer); });
        box.addEventListener('mouseleave', start);
    }
})();
