(function () {
  var root = document.documentElement;
  root.classList.add('js-ready');

  var revealEls = document.querySelectorAll('.reveal');
  if ('IntersectionObserver' in window) {
    var observer = new IntersectionObserver(
      function (entries) {
        entries.forEach(function (entry) {
          if (entry.isIntersecting) {
            entry.target.classList.add('is-visible');
            observer.unobserve(entry.target);
          }
        });
      },
      { threshold: 0.12, rootMargin: '0px 0px -28px 0px' }
    );
    revealEls.forEach(function (el) {
      observer.observe(el);
    });
  } else {
    revealEls.forEach(function (el) {
      el.classList.add('is-visible');
    });
  }

  var slides = [
    {
      src: 'screenshots/mali-diagnostics.jpg',
      alt: 'Apex Launcher Settings - Renderer showing GPU & Mali diagnostics for Mali-G57 MC2 with MobileGlues recommended',
      title: 'GPU & Mali Diagnostics',
      desc: 'Live hardware probing identifies ARM Mali architecture (Valhall JM v9 on Mali-G57 MC2), /dev/mali0 Arm kbase support, Vulkan extensions, and applies per-generation MobileGlues presets without manual guesswork.'
    },
    {
      src: 'screenshots/renderer-settings.jpg',
      alt: 'Apex Launcher Renderer settings showing NavigationRail, Global Renderer MobileGlues, Relaxed Context, and custom Vulkan driver selection',
      title: 'Renderer & Vulkan Driver Controls',
      desc: 'Material 3 Expressive adaptive navigation paired with per-renderer options, Relaxed Context toggle, system vs. imported Vulkan driver management, and ZIP driver inspection.'
    },
    {
      src: 'screenshots/panvk-zink-diagnostics.jpg',
      alt: 'Apex Launcher Mali diagnostics detecting PanVK v1.4.363 with Zink ready and Kopper Zink recommendation',
      title: 'Rootless PanVK & Kopper Zink Detection',
      desc: 'On Android 12+ Mali Bifrost, Valhall, and 5th Gen devices, imported PanVK drivers are verified alongside Vulkan extension checks, shader disk cache setup, and Kopper Zink readiness.'
    }
  ];

  var mainImg = document.getElementById('showcase-main-img');
  var captionTitle = document.getElementById('showcase-title');
  var captionDesc = document.getElementById('showcase-desc');
  var stage = document.getElementById('showcase-stage');
  var tabBtns = document.querySelectorAll('[data-slide-tab]');
  var thumbBtns = document.querySelectorAll('[data-slide-thumb]');
  var prevBtn = document.getElementById('showcase-prev');
  var nextBtn = document.getElementById('showcase-next');

  var lightbox = document.getElementById('lightbox');
  var lightboxImg = document.getElementById('lightbox-img');
  var lightboxTitle = document.getElementById('lightbox-title');
  var lightboxCaption = document.getElementById('lightbox-caption');
  var lightboxClose = document.getElementById('lightbox-close');
  var lightboxPrev = document.getElementById('lightbox-prev');
  var lightboxNext = document.getElementById('lightbox-next');

  var currentIndex = 0;

  function renderSlide(index) {
    currentIndex = (index + slides.length) % slides.length;
    var slide = slides[currentIndex];

    if (mainImg) {
      mainImg.classList.add('is-fading');
      window.setTimeout(function () {
        mainImg.src = slide.src;
        mainImg.alt = slide.alt;
        mainImg.classList.remove('is-fading');
      }, 110);
    }

    if (captionTitle) captionTitle.textContent = slide.title;
    if (captionDesc) captionDesc.textContent = slide.desc;

    tabBtns.forEach(function (btn, idx) {
      btn.classList.toggle('is-active', idx === currentIndex);
      btn.setAttribute('aria-selected', idx === currentIndex ? 'true' : 'false');
    });

    thumbBtns.forEach(function (btn, idx) {
      btn.classList.toggle('is-active', idx === currentIndex);
    });

    if (lightbox && lightbox.classList.contains('is-open')) {
      syncLightbox();
    }
  }

  function syncLightbox() {
    var slide = slides[currentIndex];
    if (lightboxImg) {
      lightboxImg.src = slide.src;
      lightboxImg.alt = slide.alt;
    }
    if (lightboxTitle) lightboxTitle.textContent = slide.title;
    if (lightboxCaption) lightboxCaption.textContent = slide.desc;
  }

  function openLightbox() {
    if (!lightbox) return;
    syncLightbox();
    lightbox.classList.add('is-open');
    lightbox.setAttribute('aria-hidden', 'false');
  }

  function closeLightbox() {
    if (!lightbox) return;
    lightbox.classList.remove('is-open');
    lightbox.setAttribute('aria-hidden', 'true');
  }

  tabBtns.forEach(function (btn) {
    btn.addEventListener('click', function () {
      renderSlide(Number(btn.getAttribute('data-slide-tab')));
    });
  });

  thumbBtns.forEach(function (btn) {
    btn.addEventListener('click', function () {
      renderSlide(Number(btn.getAttribute('data-slide-thumb')));
    });
  });

  if (prevBtn) {
    prevBtn.addEventListener('click', function () {
      renderSlide(currentIndex - 1);
    });
  }

  if (nextBtn) {
    nextBtn.addEventListener('click', function () {
      renderSlide(currentIndex + 1);
    });
  }

  if (stage) {
    stage.addEventListener('click', openLightbox);
    stage.addEventListener('keydown', function (e) {
      if (e.key === 'Enter' || e.key === ' ') {
        e.preventDefault();
        openLightbox();
      }
    });
  }

  if (lightboxClose) {
    lightboxClose.addEventListener('click', closeLightbox);
  }
  if (lightboxPrev) {
    lightboxPrev.addEventListener('click', function () {
      renderSlide(currentIndex - 1);
    });
  }
  if (lightboxNext) {
    lightboxNext.addEventListener('click', function () {
      renderSlide(currentIndex + 1);
    });
  }
  if (lightbox) {
    lightbox.addEventListener('click', function (e) {
      if (e.target === lightbox) {
        closeLightbox();
      }
    });
  }

  document.addEventListener('keydown', function (e) {
    if (!lightbox || !lightbox.classList.contains('is-open')) return;
    if (e.key === 'Escape') closeLightbox();
    if (e.key === 'ArrowLeft') renderSlide(currentIndex - 1);
    if (e.key === 'ArrowRight') renderSlide(currentIndex + 1);
  });
})();
