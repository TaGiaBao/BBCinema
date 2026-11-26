(function () {
  const box = document.querySelector('[data-status-url]');
  if (!box) return;
  const statusUrl = box.dataset.statusUrl;
  const ticketUrl = box.dataset.ticketUrl;

  async function check() {
    if (document.hidden) return;
    try {
      const res = await fetch(statusUrl, { headers: { 'Accept': 'application/json' }, cache: 'no-store' });
      if (!res.ok) return;
      const data = await res.json();
      if (data.status === 'PAID') {
        window.location.href = ticketUrl;
      } else if (data.status !== 'PENDING') {
        window.location.reload();
      }
    } catch (e) {
    }
  }

  setInterval(check, 3000);
  document.addEventListener('visibilitychange', check);
})();
