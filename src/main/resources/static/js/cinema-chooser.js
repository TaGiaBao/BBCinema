(function () {
  'use strict';
  const t = (key, fallback, ...args) => (window.bbT ? window.bbT(key, fallback) : fallback)
    .replace(/\{(\d)\}/g, (m, i) => (args[i] !== undefined ? args[i] : m));
  const modalEl = document.getElementById('cinemaChooser');
  if (!modalEl || !window.bootstrap) {
    return;
  }
  const DISMISS_KEY = 'bbCinemaChooserClosed';
  const locateBtn = modalEl.querySelector('[data-role="locate"]');
  const statusEl = modalEl.querySelector('[data-role="locate-status"]');
  const choices = Array.from(modalEl.querySelectorAll('.cinema-choices [data-lat][data-lng]'));
  const modal = new bootstrap.Modal(modalEl);

  function wasDismissed() {
    try {
      return sessionStorage.getItem(DISMISS_KEY) === '1';
    } catch (e) {
      return false;
    }
  }

  modalEl.addEventListener('hidden.bs.modal', () => {
    try {
      sessionStorage.setItem(DISMISS_KEY, '1');
    } catch (e) { }
  });

  function setStatus(text, isError) {
    statusEl.textContent = text;
    statusEl.className = 'small mb-3 ' + (isError ? 'text-danger' : 'text-muted');
  }

  function distanceKm(lat1, lng1, lat2, lng2) {
    const rad = (d) => (d * Math.PI) / 180;
    const dLat = rad(lat2 - lat1);
    const dLng = rad(lng2 - lng1);
    const a = Math.sin(dLat / 2) ** 2 + Math.cos(rad(lat1)) * Math.cos(rad(lat2)) * Math.sin(dLng / 2) ** 2;
    return 6371 * 2 * Math.asin(Math.sqrt(a));
  }

  const formatKm = (km) => (km < 1 ? Math.round(km * 1000) + ' m' : km.toLocaleString('vi-VN', { maximumFractionDigits: 1 }) + ' km');

  function onPosition(pos) {
    const { latitude, longitude } = pos.coords;
    const ranked = choices
      .map((el) => ({ el, km: distanceKm(latitude, longitude, Number(el.dataset.lat), Number(el.dataset.lng)) }))
      .sort((a, b) => a.km - b.km);
    const list = modalEl.querySelector('.cinema-choices');
    ranked.forEach(({ el, km }) => {
      const badge = el.querySelector('[data-role="distance"]');
      badge.textContent = formatKm(km);
      badge.classList.remove('d-none');
      list.appendChild(el);
    });
    const nearest = ranked[0];
    nearest.el.classList.add('nearest');
    setStatus(t('nearest', 'Rạp gần bạn nhất: {0} ({1}). Đang chọn rạp này...', nearest.el.querySelector('strong').textContent, formatKm(nearest.km)));
    window.location.href = nearest.el.href;
  }

  function onError(err) {
    locateBtn.disabled = false;
    const denied = err && err.code === 1;
    setStatus(denied
      ? t('geoDenied', 'Bạn chưa cho phép truy cập vị trí. Vui lòng chọn rạp trong danh sách bên dưới.')
      : t('geoFailed', 'Không lấy được vị trí của bạn. Vui lòng chọn rạp trong danh sách bên dưới.'), true);
  }

  locateBtn.addEventListener('click', () => {
    if (!navigator.geolocation || !window.isSecureContext) {
      setStatus(t('geoUnsupported', 'Trình duyệt không hỗ trợ lấy vị trí ở trang này. Vui lòng chọn rạp bên dưới.'), true);
      return;
    }
    if (choices.length === 0) {
      setStatus(t('noCoords', 'Các rạp chưa có toạ độ trên bản đồ. Vui lòng chọn rạp bên dưới.'), true);
      return;
    }
    locateBtn.disabled = true;
    setStatus(t('locating', 'Đang xác định vị trí của bạn...'));
    navigator.geolocation.getCurrentPosition(onPosition, onError, { enableHighAccuracy: false, timeout: 10000, maximumAge: 600000 });
  });

  if (!wasDismissed()) {
    modal.show();
  }
})();
