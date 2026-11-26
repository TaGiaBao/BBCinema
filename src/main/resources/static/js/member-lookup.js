(function () {
  'use strict';

  const panel = document.getElementById('memberPanel');
  if (!panel) {
    return;
  }
  const q = (role) => panel.querySelector('[data-role="' + role + '"]');
  const codeInput = q('member-code-input');
  const confirmedInput = q('member-confirmed-input');
  const matchedByInput = q('member-matched-by-input');
  const confirmBox = q('member-confirm-box');
  const confirmCheck = q('member-confirm');
  const search = q('member-search');
  const queryInput = q('member-query');
  const findBtn = q('member-find');
  const scanBtn = q('member-scan');
  const scanStopBtn = q('member-scan-stop');
  const view = q('member-view');
  const card = q('member-card');
  const statusEl = q('member-status');
  const ageWarning = q('member-age-warning');
  const minAge = Number(panel.dataset.minAge) || 0;
  const MEMBER_CODE = /BB[A-HJKMNP-Z2-9]{8}/;
  const lib = window.__Html5QrcodeLibrary__;
  let scanner = null;
  let busy = false;

  function setStatus(text, kind) {
    statusEl.textContent = text || '';
    statusEl.className = 'small mt-2 ' + (kind === 'error' ? 'text-danger' : 'text-muted');
  }

  function changed() {
    document.dispatchEvent(new CustomEvent('bb:member-changed'));
  }

  function setConfirmed(on) {
    confirmedInput.value = on ? 'true' : 'false';
    panel.dataset.memberPending = on ? 'false' : 'true';
  }

  function attach(member, restore) {
    const byPhone = member.matchedBy === 'PHONE' || (restore && restore.matchedBy === 'PHONE');
    codeInput.value = member.memberCode;
    matchedByInput.value = byPhone ? 'PHONE' : 'CODE';
    confirmBox.classList.toggle('d-none', !byPhone);
    confirmCheck.checked = byPhone && !!(restore && restore.confirmed);
    setConfirmed(!byPhone || confirmCheck.checked);
    panel.dataset.discountPercent = String(member.discountPercent || 0);
    q('member-name').textContent = member.fullName;
    q('member-code').textContent = member.memberCode || '';
    const info = ['Hạng ' + member.tierLabel + (member.discountPercent > 0 ? ' · giảm ' + member.discountPercent + '%' : '')];
    if (member.maskedPhone) {
      info.push(member.maskedPhone);
    }
    if (member.age !== null && member.age !== undefined) {
      info.push(member.age + ' tuổi');
    }
    q('member-info').textContent = info.join(' · ');
    const ageKnown = member.age !== null && member.age !== undefined;
    let warning = '';
    if (minAge > 0 && !ageKnown) {
      warning = 'Thành viên chưa có ngày sinh. Kiểm tra giấy tờ: phim yêu cầu từ ' + minAge + ' tuổi.';
    } else if (minAge > 0 && member.age < minAge) {
      warning = 'Theo ngày sinh đã khai, khách mới ' + member.age + ' tuổi, chưa đủ ' + minAge + ' tuổi để xem phim này.';
    }
    ageWarning.textContent = warning;
    ageWarning.classList.toggle('d-none', !warning);
    card.classList.remove('d-none');
    search.classList.add('d-none');
    setStatus(byPhone
      ? 'Tìm theo số điện thoại: hỏi khách họ tên đầy đủ rồi đánh dấu xác nhận trước khi bán vé.'
      : 'Đã gắn khách thành viên vào đơn. Điểm được tích khi đơn thanh toán xong.');
    changed();
  }

  function detach() {
    codeInput.value = '';
    matchedByInput.value = '';
    confirmCheck.checked = false;
    confirmBox.classList.add('d-none');
    confirmedInput.value = 'false';
    delete panel.dataset.memberPending;
    delete panel.dataset.discountPercent;
    card.classList.add('d-none');
    search.classList.remove('d-none');
    queryInput.value = '';
    setStatus('');
    changed();
    queryInput.focus();
  }

  function lookup(text, restore) {
    const value = String(text || '').trim();
    if (!value || busy) {
      return;
    }
    busy = true;
    findBtn.disabled = true;
    setStatus('Đang tìm thành viên...');
    const body = new URLSearchParams({ q: value, showtimeId: panel.dataset.showtimeId || '' });
    const headers = Object.assign({ Accept: 'application/json' }, window.bbCsrf ? window.bbCsrf() : {});
    fetch(panel.dataset.lookupUrl, {
      method: 'POST', headers: headers, body: body, credentials: 'same-origin', redirect: 'manual'
    })
      .then((response) => {
        const json = (response.headers.get('Content-Type') || '').indexOf('application/json') !== -1;
        if (response.ok && json) {
          return response.json().then((member) => attach(member, restore));
        }
        if (json) {
          return response.json().then((data) => setStatus((data && data.message) || 'Không tìm thấy thành viên', 'error'));
        }
        setStatus('Không tra cứu được (hết ca hoặc phiên đăng nhập). Tải lại trang.', 'error');
      })
      .catch(() => setStatus('Không kết nối được máy chủ, thử lại.', 'error'))
      .finally(() => {
        busy = false;
        findBtn.disabled = false;
      });
  }

  function showScanning(on) {
    view.classList.toggle('d-none', !on);
    scanStopBtn.classList.toggle('d-none', !on);
    scanBtn.disabled = on;
  }

  async function stopScan() {
    if (scanner) {
      const s = scanner;
      scanner = null;
      try {
        await s.stop();
        s.clear();
      } catch (e) { }
    }
    showScanning(false);
  }

  function onScan(text) {
    if (!scanner) {
      return;
    }
    const match = String(text || '').toUpperCase().match(MEMBER_CODE);
    if (!match) {
      setStatus('Mã QR này không phải mã thành viên BBCinema.', 'error');
      return;
    }
    if (navigator.vibrate) {
      navigator.vibrate(80);
    }
    stopScan();
    queryInput.value = match[0];
    lookup(match[0]);
  }

  async function startScan() {
    if (!window.isSecureContext) {
      setStatus('Trình duyệt chỉ cho mở camera trên localhost hoặc HTTPS. Hãy nhập mã thành viên.', 'error');
      return;
    }
    if (!lib || !navigator.mediaDevices) {
      setStatus('Trình duyệt này không hỗ trợ camera. Hãy nhập mã thành viên.', 'error');
      return;
    }
    showScanning(true);
    setStatus('Đưa mã QR thành viên vào khung hình.');
    scanner = new lib.Html5Qrcode('memberScannerView', { verbose: false });
    try {
      await scanner.start({ facingMode: 'environment' }, { fps: 10, qrbox: { width: 220, height: 220 } }, onScan, () => {});
    } catch (err) {
      scanner = null;
      showScanning(false);
      const denied = err && (String(err).includes('NotAllowed') || String(err).includes('Permission'));
      setStatus(denied
        ? 'Bạn đã chặn quyền camera. Cho phép camera trong trình duyệt rồi thử lại.'
        : 'Không mở được camera (' + err + '). Hãy nhập mã thành viên.', 'error');
    }
  }

  codeInput.value = '';
  confirmedInput.value = 'false';
  matchedByInput.value = '';

  confirmCheck.addEventListener('change', () => {
    setConfirmed(confirmCheck.checked);
    changed();
  });

  findBtn.addEventListener('click', () => lookup(queryInput.value));
  queryInput.addEventListener('keydown', (e) => {
    if (e.key === 'Enter') {
      e.preventDefault();
      lookup(queryInput.value);
    }
  });
  scanBtn.addEventListener('click', startScan);
  scanStopBtn.addEventListener('click', () => {
    stopScan();
    setStatus('');
  });
  q('member-clear').addEventListener('click', detach);
  window.addEventListener('pagehide', stopScan);

  if (panel.dataset.keptCode) {
    queryInput.value = panel.dataset.keptCode;
    lookup(panel.dataset.keptCode, {
      matchedBy: panel.dataset.keptMatchedBy,
      confirmed: panel.dataset.keptConfirmed === 'true'
    });
  }
})();
