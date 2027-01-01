(() => {
  'use strict';

  const STORAGE_KEYS = {
    GARAGE: 'as_v2_garage',
    WALLET: 'as_v2_wallet',
    PROFILE: 'as_v2_profile',
    LEGACY_GEMINI_KEY: 'as_v2_gemini_key'
  };

  const SCAN_COOLDOWN_MS = 6000;
  const DEFAULT_BASE_LIMIT = 5;
  const BRANDS = ['All', 'Porsche', 'Ferrari', 'McLaren', 'Lamborghini', 'BMW', 'Chevrolet', 'Nissan', 'Ford', 'Bugatti'];

  const RARITY_TIERS = {
    COMMON: { key: 'COMMON', label: 'Daily Driver', color: '#52525B' },
    UNCOMMON: { key: 'UNCOMMON', label: 'Street Tuned', color: '#335C81' },
    RARE: { key: 'RARE', label: 'Track Weapon', color: '#475569' },
    EPIC: { key: 'EPIC', label: 'Supercar', color: '#335C81' },
    LEGENDARY: { key: 'LEGENDARY', label: 'Hypercar', color: '#18181B' }
  };

  const BOOSTER_PACKS = [
    { id: 'plus_1', title: '+1 Extra Snap', subtitle: 'Quick bonus scan for today', coinCost: 50, extraSnaps: 1 },
    { id: 'plus_3', title: '+3 Extra Snaps', subtitle: 'Popular mid-hunt refill', coinCost: 120, extraSnaps: 3 },
    { id: 'plus_5', title: '+5 Extra Snaps', subtitle: 'Best coin value for full meets', coinCost: 180, extraSnaps: 5 }
  ];

  const ICONS = {
    bolt: '<svg class="lucide-icon" viewBox="0 0 24 24" aria-hidden="true"><polygon points="13 2 3 14 12 14 11 22 21 10 12 10 13 2"/></svg>',
    gauge: '<svg class="lucide-icon" viewBox="0 0 24 24" aria-hidden="true"><path d="m12 14 4-4"/><path d="M3.34 19a10 10 0 1 1 17.32 0"/></svg>',
    pin: '<svg class="lucide-icon" viewBox="0 0 24 24" aria-hidden="true"><path d="M20 10c0 6-8 12-8 12s-8-6-8-12a8 8 0 0 1 16 0Z"/><circle cx="12" cy="10" r="3"/></svg>',
    star: '<svg class="lucide-icon" viewBox="0 0 24 24" aria-hidden="true"><polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/></svg>',
    share: '<svg class="lucide-icon" viewBox="0 0 24 24" aria-hidden="true"><circle cx="18" cy="5" r="3"/><circle cx="6" cy="12" r="3"/><circle cx="18" cy="19" r="3"/><line x1="8.59" y1="13.51" x2="15.42" y2="17.49"/><line x1="15.41" y1="6.51" x2="8.59" y2="10.49"/></svg>',
    car: '<svg class="lucide-icon" viewBox="0 0 24 24" aria-hidden="true"><path d="M19 17h2c.6 0 1-.4 1-1v-3c0-.9-.7-1.7-1.5-1.9C18.7 10.6 16 10 16 10s-1.3-1.4-2.2-2.3c-.5-.4-1.1-.7-1.8-.7H5c-.6 0-1.1.4-1.4.9l-1.4 2.9A3.7 3.7 0 0 0 2 12v4c0 .6.4 1 1 1h2"/><circle cx="7" cy="17" r="2"/><path d="M9 17h6"/><circle cx="17" cy="17" r="2"/></svg>',
    shield: '<svg class="lucide-icon" viewBox="0 0 24 24" aria-hidden="true"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10"/><path d="m9 12 2 2 4-4"/></svg>',
    close: '<svg class="lucide-icon" viewBox="0 0 24 24" aria-hidden="true"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>',
    check: '<svg class="lucide-icon" viewBox="0 0 24 24" aria-hidden="true"><polyline points="20 6 9 17 4 12"/></svg>',
    alert: '<svg class="lucide-icon" viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="12" r="10"/><line x1="12" y1="8" x2="12" y2="12"/><line x1="12" y1="16" x2="12.01" y2="16"/></svg>'
  };

  function todayKey() {
    const d = new Date();
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
  }

  function safeParse(raw, fallback) {
    try {
      return raw ? JSON.parse(raw) : fallback;
    } catch {
      return fallback;
    }
  }

  function loadInitialState() {
    const storedWallet = safeParse(localStorage.getItem(STORAGE_KEYS.WALLET), null);
    const today = todayKey();
    let wallet = storedWallet && typeof storedWallet === 'object'
      ? {
          baseDailyLimit: DEFAULT_BASE_LIMIT,
          extraSnapsToday: storedWallet.dayKey === today ? Number(storedWallet.extraSnapsToday || 0) : 0,
          snapsUsedToday: storedWallet.dayKey === today ? Number(storedWallet.snapsUsedToday || 0) : 0,
          coinBalance: Math.max(0, Number(storedWallet.coinBalance || 0)),
          dayKey: today
        }
      : {
          baseDailyLimit: DEFAULT_BASE_LIMIT,
          extraSnapsToday: 0,
          snapsUsedToday: 0,
          coinBalance: 0,
          dayKey: today
        };

    const storedProfile = safeParse(localStorage.getItem(STORAGE_KEYS.PROFILE), null);
    const profile = storedProfile && typeof storedProfile === 'object'
      ? {
          username: String(storedProfile.username || 'Spotter').slice(0, 28),
          approxLocation: storedProfile.approxLocation !== false
        }
      : { username: 'Spotter', approxLocation: true };

    const storedGarage = safeParse(localStorage.getItem(STORAGE_KEYS.GARAGE), []);
    const garage = Array.isArray(storedGarage) ? storedGarage : [];

    localStorage.removeItem(STORAGE_KEYS.LEGACY_GEMINI_KEY);

    return {
      activeTab: 'garage',
      garage,
      searchQuery: '',
      brandFilter: 'All',
      tierFilter: null,
      sortOrder: 'newest',
      wallet,
      profile,
      radarMode: 'street',
      radarTier: null,
      radarZoom: 1,
      selectedRadarId: null,
      isAnalyzing: false,
      lastScanAt: 0,
      cameraStream: null,
      cameraDevices: [],
      selectedDeviceId: '',
      facingMode: 'environment',
      torchOn: false,
      pendingImageDataUrl: null,
      capturedFrameDataUrl: null,
      shopMessage: null
    };
  }

  const state = loadInitialState();

  function persistState() {
    try {
      localStorage.setItem(STORAGE_KEYS.WALLET, JSON.stringify(state.wallet));
      localStorage.setItem(STORAGE_KEYS.PROFILE, JSON.stringify(state.profile));
      localStorage.setItem(STORAGE_KEYS.GARAGE, JSON.stringify(state.garage));
    } catch {
      showToast('Browser storage quota is nearly full. Consider removing older photos.');
    }
  }

  // ==================== HELPERS ====================
  function escapeHtml(str) {
    return String(str ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function formatUsd(amount) {
    return new Intl.NumberFormat('en-US', {
      style: 'currency',
      currency: 'USD',
      maximumFractionDigits: 0
    }).format(Number(amount) || 0);
  }

  function totalDailyLimit() {
    return state.wallet.baseDailyLimit + state.wallet.extraSnapsToday;
  }

  function remainingSnaps() {
    return Math.max(0, totalDailyLimit() - state.wallet.snapsUsedToday);
  }

  function deriveHandle(name) {
    const clean = (name || 'spotter').toLowerCase().replace(/[^a-z0-9_]/g, '_').replace(/_+/g, '_').replace(/^_|_$/g, '');
    return `@${clean || 'spotter'}`;
  }

  function tierForScore(score) {
    const s = Math.max(1, Math.min(100, Number(score) || 25));
    if (s >= 90) return RARITY_TIERS.LEGENDARY;
    if (s >= 75) return RARITY_TIERS.EPIC;
    if (s >= 55) return RARITY_TIERS.RARE;
    if (s >= 30) return RARITY_TIERS.UNCOMMON;
    return RARITY_TIERS.COMMON;
  }

  function coinsForScore(score) {
    const s = Math.max(1, Math.min(100, Number(score) || 25));
    return Math.max(10, Math.min(100, Math.round(10 + s * 0.9)));
  }

  let toastTimer = null;
  function showToast(msg) {
    const el = document.getElementById('toast');
    if (!el) return;
    el.textContent = msg;
    el.hidden = false;
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => {
      el.hidden = true;
    }, 3000);
  }

  // ==================== NAVIGATION ====================
  const VALID_TABS = ['garage', 'radar', 'spot', 'friends', 'community'];

  function switchTab(tab, updateHash = true) {
    if (!VALID_TABS.includes(tab)) tab = 'garage';
    state.activeTab = tab;

    document.querySelectorAll('.tab-screen').forEach((sec) => {
      sec.classList.toggle('active', sec.id === `screen-${tab}`);
    });

    document.querySelectorAll('[data-nav]').forEach((btn) => {
      const isMatch = btn.getAttribute('data-nav') === tab;
      btn.classList.toggle('active', isMatch);
      if (btn.classList.contains('nav-item')) {
        if (isMatch) btn.setAttribute('aria-current', 'page');
        else btn.removeAttribute('aria-current');
      }
    });

    if (updateHash && window.location.hash !== `#${tab}`) {
      history.replaceState(null, '', `#${tab}`);
    }

    if (tab === 'spot') {
      document.getElementById('spotIdleTitle').textContent = 'Requesting Camera Access';
      document.getElementById('spotIdleDesc').textContent = 'Allow camera permission in your browser to open the live viewfinder, or upload a car photo.';
      renderSpotTab();
      ensureCameraStarted(false);
    } else {
      stopCamera();
    }

    if (tab === 'radar') renderRadar();
    if (tab === 'community') renderCommunity();
  }

  // ==================== WALLET & PROFILE SUMMARY ====================
  function renderTopWalletAndProfile() {
    const rem = remainingSnaps();
    const limit = totalDailyLimit();
    const coins = state.wallet.coinBalance;
    const summaryText = `${rem}/${limit} Snaps • ${coins} Coins`;

    const topWallet = document.getElementById('topWalletText');
    const sideWallet = document.getElementById('sideWalletText');
    const spotQuota = document.getElementById('spotQuotaText');
    const profileWallet = document.getElementById('profileWalletLine');

    if (topWallet) topWallet.textContent = `${rem}/${limit} • ${coins} Coins`;
    if (sideWallet) sideWallet.textContent = summaryText;
    if (spotQuota) spotQuota.textContent = summaryText;
    if (profileWallet) profileWallet.textContent = `${rem}/${limit} snaps left • ${coins} Coins`;

    const totalXp = state.garage.reduce((sum, c) => sum + (Number(c.pointsAwarded) || 0), 0);
    const xpEl = document.getElementById('profileXpText');
    const xpFill = document.getElementById('profileXpFill');
    if (xpEl) xpEl.textContent = `${totalXp.toLocaleString('en-US')} TOTAL XP`;
    if (xpFill) xpFill.style.width = `${Math.max(4, Math.min(100, ((totalXp % 1000) / 1000) * 100))}%`;

    const nameEl = document.getElementById('profileDisplayName');
    const handleEl = document.getElementById('profileHandleLine');
    const avatarEl = document.getElementById('profileAvatarInitial');
    if (nameEl) nameEl.textContent = state.profile.username;
    if (handleEl) handleEl.textContent = `${deriveHandle(state.profile.username)} • Local Mode`;
    if (avatarEl) avatarEl.textContent = (state.profile.username[0] || 'S').toUpperCase();

    const approxToggle = document.getElementById('approxLocationToggle');
    if (approxToggle) approxToggle.checked = state.profile.approxLocation;
    const radarBadge = document.getElementById('radarPrivacyBadge');
    if (radarBadge) radarBadge.textContent = state.profile.approxLocation ? '~1.1 km' : 'Exact';
  }

  // ==================== GARAGE RENDER ====================
  function filteredGarageCars() {
    const q = state.searchQuery.trim().toLowerCase();
    const list = state.garage.filter((car) => {
      const matchesQ = !q ||
        `${car.year} ${car.make} ${car.model} ${car.trim} ${car.locationName}`.toLowerCase().includes(q);
      const matchesBrand = state.brandFilter === 'All' || (car.make || '').toLowerCase() === state.brandFilter.toLowerCase();
      const matchesTier = !state.tierFilter || car.rarityTierKey === state.tierFilter;
      return matchesQ && matchesBrand && matchesTier;
    });

    list.sort((a, b) => {
      switch (state.sortOrder) {
        case 'rarity': return (b.rarityScore || 0) - (a.rarityScore || 0);
        case 'points': return (b.pointsAwarded || 0) - (a.pointsAwarded || 0);
        case 'value': return (b.estimatedPriceUsd || 0) - (a.estimatedPriceUsd || 0);
        case 'speed': return (b.topSpeedMph || 0) - (a.topSpeedMph || 0);
        default: return (b.timestamp || 0) - (a.timestamp || 0);
      }
    });
    return list;
  }

  function renderGarage() {
    const totalPts = state.garage.reduce((s, c) => s + (Number(c.pointsAwarded) || 0), 0);
    const totalVal = state.garage.reduce((s, c) => s + (Number(c.estimatedPriceUsd) || 0), 0);
    const rarest = state.garage.reduce((best, c) => (!best || (c.rarityScore || 0) > (best.rarityScore || 0) ? c : best), null);
    const peak = state.garage.reduce((max, c) => Math.max(max, Number(c.topSpeedMph) || 0), 0);

    document.getElementById('garageCountSubtitle').textContent =
      `${state.garage.length} ${state.garage.length === 1 ? 'spotted vehicle' : 'spotted vehicles'}`;
    document.getElementById('garageEstValue').textContent = formatUsd(totalVal);
    document.getElementById('garageTotalPoints').textContent = `${totalPts.toLocaleString('en-US')} PTS`;
    document.getElementById('garageRarestModel').textContent = rarest ? rarest.model : 'None';
    document.getElementById('garagePeakSpeed').textContent = `${peak} MPH`;

    document.getElementById('garageBrandChips').innerHTML = BRANDS.map((brand) => {
      const active = state.brandFilter === brand;
      return `<button class="chip ${active ? 'active' : ''}" type="button" data-brand="${escapeHtml(brand)}">${escapeHtml(brand)}</button>`;
    }).join('');

    const tierHtml = [
      `<button class="chip ${!state.tierFilter ? 'active' : ''}" type="button" data-tier="ALL">All Ranks</button>`,
      ...Object.values(RARITY_TIERS).map((tier) => {
        const active = state.tierFilter === tier.key;
        const style = active
          ? `background:${tier.color}; border-color:${tier.color};`
          : `color:${tier.color};`;
        return `<button class="chip ${active ? 'tier-active' : ''}" type="button" data-tier="${tier.key}" style="${style}">${escapeHtml(tier.label)}</button>`;
      })
    ].join('');
    document.getElementById('garageTierChips').innerHTML = tierHtml;

    const cars = filteredGarageCars();
    const listEl = document.getElementById('garageCarList');

    if (cars.length === 0) {
      const hasFilters = state.searchQuery.trim() || state.brandFilter !== 'All' || state.tierFilter;
      listEl.innerHTML = `
        <div class="empty-card">
          <div class="empty-icon">${ICONS.car}</div>
          <h3>${hasFilters ? 'No vehicles match your filters' : 'No vehicles spotted yet'}</h3>
          <p>${hasFilters ? 'Clear search or brand filters to view your garage.' : 'Open Spot Camera to scan a real car with your webcam or upload a photo.'}</p>
          <button class="btn-primary-tactile" id="emptyGarageBtn" type="button" style="width:100%;">
            ${hasFilters ? 'Reset Filters' : 'Open Spot Camera'}
          </button>
        </div>
      `;
      document.getElementById('emptyGarageBtn').addEventListener('click', () => {
        if (hasFilters) {
          state.searchQuery = '';
          state.brandFilter = 'All';
          state.tierFilter = null;
          document.getElementById('garageSearchInput').value = '';
          document.getElementById('garageSearchClear').hidden = true;
          renderGarage();
        } else {
          switchTab('spot');
        }
      });
      return;
    }

    listEl.innerHTML = cars.map((car) => {
      const tier = RARITY_TIERS[car.rarityTierKey] || RARITY_TIERS.COMMON;
      return `
        <article class="car-card" data-car-id="${escapeHtml(car.id)}" tabindex="0">
          <div class="car-card-header">
            <div class="rarity-label-group">
              ${ICONS.star}
              <span class="rarity-tier-text" style="color:${tier.color};">${escapeHtml(tier.label)}</span>
              <span class="rarity-score-text">&bull; ${car.rarityScore}/100</span>
            </div>
            <span class="pts-text">+${car.pointsAwarded} PTS</span>
          </div>
          <div class="car-photo-wrap">
            <img src="${escapeHtml(car.imageDataUrl)}" alt="${escapeHtml(car.make)} ${escapeHtml(car.model)}" loading="lazy">
            <button class="share-fab" type="button" data-share-car="${escapeHtml(car.id)}" aria-label="Share ${escapeHtml(car.make)} ${escapeHtml(car.model)}">
              ${ICONS.share}
            </button>
          </div>
          <div class="car-card-body">
            <div>
              <h3 class="car-title">${escapeHtml(car.year)} ${escapeHtml(car.make)} ${escapeHtml(car.model)}</h3>
              <p class="car-trim">${escapeHtml(car.trim)}</p>
            </div>
            <div class="mini-specs">
              ${car.isManualCapture
                ? `<span class="mini-spec-item">${ICONS.car} Photo Capture</span><span class="mini-spec-item">${ICONS.check} Local Spot</span>`
                : `<span class="mini-spec-item">${ICONS.bolt} ${car.horsepower} HP</span><span class="mini-spec-item">${ICONS.gauge} ${car.zeroToSixtyMph}s 0-60</span><span class="mini-spec-item">${car.topSpeedMph} MPH</span>`
              }
            </div>
            <div class="car-loc-row">${ICONS.pin}<span>${escapeHtml(car.locationName)}</span></div>
          </div>
        </article>
      `;
    }).join('');
  }

  // ==================== RADAR MAP (ONLY USER'S REAL SIGHTINGS) ====================
  function renderRadar() {
    document.getElementById('mapStreetLayer').hidden = state.radarMode !== 'street';
    document.getElementById('mapRadarLayer').hidden = state.radarMode !== 'radar';
    document.getElementById('radarModeLabel').textContent = state.radarMode === 'radar' ? 'Radar' : 'Street';

    document.getElementById('radarTierChips').innerHTML = [
      `<button class="chip ${!state.radarTier ? 'active' : ''}" type="button" data-rtier="ALL">All Ranks</button>`,
      ...Object.values(RARITY_TIERS).map((tier) => {
        const active = state.radarTier === tier.key;
        const style = active ? `background:${tier.color}; border-color:${tier.color};` : `color:${tier.color};`;
        return `<button class="chip ${active ? 'tier-active' : ''}" type="button" data-rtier="${tier.key}" style="${style}">${escapeHtml(tier.label)}</button>`;
      })
    ].join('');

    const pinned = state.garage.filter((c) => {
      if (typeof c.lat !== 'number' || typeof c.lng !== 'number') return false;
      if (state.radarTier && c.rarityTierKey !== state.radarTier) return false;
      return true;
    });

    document.getElementById('radarCountLabel').textContent = `${pinned.length} ${pinned.length === 1 ? 'pin' : 'pins'} plotted`;
    document.getElementById('radarEmptyBanner').hidden = pinned.length > 0;

    const container = document.getElementById('radarPinsContainer');
    if (pinned.length === 0) {
      container.innerHTML = '';
      document.getElementById('sightingPreviewCard').hidden = true;
      return;
    }

    const centerLat = pinned[0].lat;
    const centerLng = pinned[0].lng;
    const spread = 0.08 / state.radarZoom;

    container.innerHTML = pinned.map((car) => {
      const tier = RARITY_TIERS[car.rarityTierKey] || RARITY_TIERS.COMMON;
      const dx = ((car.lng - centerLng) / spread) * 35;
      const dy = ((centerLat - car.lat) / spread) * 35;
      const left = Math.max(10, Math.min(90, 50 + dx));
      const top = Math.max(18, Math.min(82, 50 + dy));
      const selected = state.selectedRadarId === car.id;
      return `
        <button class="map-pin-btn ${selected ? 'selected' : ''}" type="button" data-radar-id="${escapeHtml(car.id)}" style="left:${left}%; top:${top}%;">
          <span class="pin-dot" style="background:${selected ? '#FFFFFF' : tier.color};"></span>
          <span>${escapeHtml(car.model)}</span>
        </button>
      `;
    }).join('');

    const activePin = pinned.find((c) => c.id === state.selectedRadarId);
    const previewCard = document.getElementById('sightingPreviewCard');
    if (activePin) {
      document.getElementById('previewImg').src = activePin.imageDataUrl;
      document.getElementById('previewTitle').textContent = `${activePin.year} ${activePin.make} ${activePin.model}`;
      document.getElementById('previewMeta').textContent = activePin.locationName;
      previewCard.hidden = false;
    } else {
      previewCard.hidden = true;
    }
  }

  // ==================== REAL WEBRTC CAMERA & PHOTO UPLOAD ====================
  async function populateCameraDevices() {
    if (!navigator.mediaDevices || !navigator.mediaDevices.enumerateDevices) return;
    try {
      const devices = await navigator.mediaDevices.enumerateDevices();
      state.cameraDevices = devices.filter((d) => d.kind === 'videoinput');
      const select = document.getElementById('cameraDeviceSelect');
      if (!select) return;
      select.innerHTML = '<option value="">Default Camera</option>' +
        state.cameraDevices.map((d, i) => `<option value="${escapeHtml(d.deviceId)}" ${state.selectedDeviceId === d.deviceId ? 'selected' : ''}>${escapeHtml(d.label || `Camera ${i + 1}`)}</option>`).join('');
    } catch {
      // Ignore device enumeration errors
    }
  }

  async function ensureCameraStarted(forceRetry = false) {
    if (state.cameraStream) return;
    if (state.pendingImageDataUrl && !forceRetry) return;
    if (forceRetry) state.pendingImageDataUrl = null;

    if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
      renderSpotTab('Camera API requires HTTPS or localhost. Upload or drop a car photo instead.');
      return;
    }

    const primaryConstraints = {
      video: state.selectedDeviceId
        ? { deviceId: { exact: state.selectedDeviceId }, width: { ideal: 1280 }, height: { ideal: 720 } }
        : { facingMode: { ideal: state.facingMode }, width: { ideal: 1280 }, height: { ideal: 720 } },
      audio: false
    };

    let stream = null;
    try {
      stream = await navigator.mediaDevices.getUserMedia(primaryConstraints);
    } catch (firstErr) {
      if (firstErr && (firstErr.name === 'OverconstrainedError' || firstErr.name === 'NotFoundError' || firstErr.name === 'ConstraintNotSatisfiedError')) {
        state.selectedDeviceId = '';
        try {
          stream = await navigator.mediaDevices.getUserMedia({ video: true, audio: false });
        } catch (fallbackErr) {
          handleCameraError(fallbackErr);
          return;
        }
      } else {
        handleCameraError(firstErr);
        return;
      }
    }

    if (!stream) return;
    if (state.activeTab !== 'spot') {
      stream.getTracks().forEach((t) => t.stop());
      return;
    }

    state.cameraStream = stream;
    const videoEl = document.getElementById('spotVideo');
    videoEl.srcObject = stream;
    videoEl.classList.toggle('mirrored', state.facingMode === 'user' && !state.selectedDeviceId);
    await videoEl.play().catch(() => {});
    await populateCameraDevices();
    renderSpotTab();
  }

  function handleCameraError(err) {
    const name = err?.name || '';
    let message = 'Allow camera permission in your browser or upload a car photo to capture.';
    if (name === 'NotAllowedError' || name === 'PermissionDeniedError') {
      message = 'Camera permission is blocked. Allow camera access in your browser bar, then click Open Camera.';
    } else if (name === 'NotFoundError' || name === 'DevicesNotFoundError') {
      message = 'No camera detected on this device. Connect a webcam or upload a car photo below.';
    } else if (name === 'NotReadableError' || name === 'TrackStartError') {
      message = 'Your camera is currently busy in another app. Close it and click Open Camera.';
    } else if (name === 'SecurityError') {
      message = 'Browser policy prevented live camera access here. Open over HTTPS or upload a car photo.';
    }
    renderSpotTab(message);
  }

  function stopCamera() {
    if (state.cameraStream) {
      state.cameraStream.getTracks().forEach((t) => t.stop());
      state.cameraStream = null;
    }
    const videoEl = document.getElementById('spotVideo');
    if (videoEl) videoEl.srcObject = null;
    state.torchOn = false;
  }

  async function toggleTorch() {
    if (!state.cameraStream) {
      showToast('Start a live camera stream first.');
      return;
    }
    const track = state.cameraStream.getVideoTracks()[0];
    if (!track || !track.getCapabilities) {
      showToast('Torch control not supported by this camera.');
      return;
    }
    const caps = track.getCapabilities();
    if (!caps.torch) {
      showToast('Torch hardware is not available on this device.');
      return;
    }
    const next = !state.torchOn;
    try {
      await track.applyConstraints({ advanced: [{ torch: next }] });
      state.torchOn = next;
      document.getElementById('modalTorchBtn').textContent = `Torch: ${next ? 'On' : 'Off'}`;
    } catch {
      showToast('Could not toggle torch on this camera.');
    }
  }

  function renderSpotTab(fallbackNotice) {
    const videoEl = document.getElementById('spotVideo');
    const stillEl = document.getElementById('spotStillImg');
    const idleEl = document.getElementById('spotIdleState');
    const reticleEl = document.getElementById('spotReticle');
    const limitCard = document.getElementById('spotLimitCard');
    const shutterBtn = document.getElementById('shutterBtn');

    const hasStream = Boolean(state.cameraStream);
    const hasStill = Boolean(state.pendingImageDataUrl);

    videoEl.hidden = !hasStream || hasStill;
    stillEl.hidden = !hasStill;
    if (hasStill) stillEl.src = state.pendingImageDataUrl;

    idleEl.hidden = hasStream || hasStill;
    reticleEl.hidden = !hasStream && !hasStill;

    if (fallbackNotice && !hasStream && !hasStill) {
      document.getElementById('spotIdleTitle').textContent = 'Camera Off or Unavailable';
      document.getElementById('spotIdleDesc').textContent = fallbackNotice;
    }

    const outOfSnaps = remainingSnaps() <= 0;
    limitCard.hidden = !outOfSnaps;
    shutterBtn.disabled = outOfSnaps || state.isAnalyzing;
  }

  function resizeImageToJpeg(sourceEl, maxDim, quality) {
    const sw = sourceEl.videoWidth || sourceEl.naturalWidth || 1280;
    const sh = sourceEl.videoHeight || sourceEl.naturalHeight || 720;
    const scale = Math.min(1, maxDim / Math.max(sw, sh));
    const dw = Math.max(1, Math.round(sw * scale));
    const dh = Math.max(1, Math.round(sh * scale));
    const canvas = document.createElement('canvas');
    canvas.width = dw;
    canvas.height = dh;
    const ctx = canvas.getContext('2d');
    ctx.drawImage(sourceEl, 0, 0, dw, dh);
    return canvas.toDataURL('image/jpeg', quality);
  }

  function handleUploadedFile(file) {
    if (!file || !file.type.startsWith('image/')) {
      showToast('Please select a valid image file.');
      return;
    }
    const reader = new FileReader();
    reader.onload = () => {
      const img = new Image();
      img.onload = () => {
        state.pendingImageDataUrl = resizeImageToJpeg(img, 1080, 0.85);
        stopCamera();
        renderSpotTab();
        showToast('Photo loaded — tap shutter to scan.');
      };
      img.src = String(reader.result);
    };
    reader.readAsDataURL(file);
  }

  function getCurrentCoords() {
    return new Promise((resolve) => {
      if (!navigator.geolocation) {
        resolve({ lat: 0, lng: 0, label: 'Location Unavailable' });
        return;
      }
      navigator.geolocation.getCurrentPosition(
        (pos) => {
          let lat = pos.coords.latitude;
          let lng = pos.coords.longitude;
          if (state.profile.approxLocation) {
            lat = Math.round(lat * 100) / 100;
            lng = Math.round(lng * 100) / 100;
          }
          resolve({
            lat,
            lng,
            label: state.profile.approxLocation ? `Approx (${lat.toFixed(2)}, ${lng.toFixed(2)})` : `${lat.toFixed(4)}, ${lng.toFixed(4)}`
          });
        },
        () => resolve({ lat: 0, lng: 0, label: 'Location Private' }),
        { enableHighAccuracy: false, timeout: 3500, maximumAge: 60000 }
      );
    });
  }

  // ==================== KEY-FREE CAPTURE & OPTIONAL HOST SCAN ====================
  async function tryOptionalHostScan(base64Jpeg) {
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), 15000);
    try {
      const res = await fetch('/.netlify/functions/scan', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ imageBase64: base64Jpeg, mimeType: 'image/jpeg' }),
        signal: controller.signal
      });
      if (!res.ok) return null;
      const parsed = await res.json().catch(() => null);
      if (!parsed || typeof parsed !== 'object') return null;

      // Normalize response from Netlify scan.mjs (isRealCar / isScreenOrDisplay / isToyOrModel / EXOTIC)
      const isCar = typeof parsed.isRealCar === 'boolean' ? parsed.isRealCar : Boolean(parsed.isCar);
      const isCheatFlag = Boolean(parsed.isScreenOrDisplay || parsed.isToyOrModel);
      const isRealPhoto = typeof parsed.isRealPhoto === 'boolean'
        ? parsed.isRealPhoto
        : !isCheatFlag;

      const flags = Array.isArray(parsed.detectionFlags) ? [...parsed.detectionFlags] : [];
      if (parsed.isScreenOrDisplay) flags.push('Screen or printed image detected');
      if (parsed.isToyOrModel) flags.push('Toy or scale model detected');
      if (!isCar && parsed.detectedSubject) flags.push(`Detected: ${parsed.detectedSubject}`);

      let normalizedScore = Number(parsed.rarityScore);
      if (!Number.isFinite(normalizedScore) || normalizedScore <= 0) {
        const tierKey = String(parsed.rarityTier || '').toUpperCase();
        normalizedScore = tierKey === 'LEGENDARY' ? 92
          : (tierKey === 'EXOTIC' || tierKey === 'EPIC') ? 80
          : tierKey === 'RARE' ? 62
          : tierKey === 'UNCOMMON' ? 38 : 22;
      }

      return {
        ...parsed,
        isCar,
        isRealPhoto,
        detectionFlags: flags,
        rarityScore: Math.max(1, Math.min(100, Math.round(normalizedScore)))
      };
    } catch {
      return null;
    } finally {
      clearTimeout(timer);
    }
  }

  async function saveCarSpotRecord(fields, captureDataUrl, isManualCapture) {
    const thumbImg = new Image();
    await new Promise((res) => {
      thumbImg.onload = res;
      thumbImg.onerror = res;
      thumbImg.src = captureDataUrl;
    });
    const storedPhotoUrl = thumbImg.naturalWidth > 0 ? resizeImageToJpeg(thumbImg, 640, 0.78) : captureDataUrl;
    const coords = await getCurrentCoords();

    const rarityScore = Math.max(1, Math.min(100, Number(fields.rarityScore) || (isManualCapture ? 35 : 35)));
    const tier = tierForScore(rarityScore);
    const coinsAwarded = isManualCapture ? 25 : coinsForScore(rarityScore);
    const pointsAwarded = isManualCapture ? 250 : rarityScore * 12;

    const car = {
      id: `spot_${Date.now()}`,
      make: String(fields.make || 'Unknown').trim(),
      model: String(fields.model || 'Vehicle').trim(),
      year: Math.max(1900, Math.min(2030, Number(fields.year) || new Date().getFullYear())),
      trim: String(fields.trim || 'Base').trim() || 'Base',
      rarityScore,
      rarityTierKey: tier.key,
      pointsAwarded,
      isManualCapture: Boolean(isManualCapture),
      horsepower: isManualCapture ? 0 : (Number(fields.horsepower) || 300),
      zeroToSixtyMph: isManualCapture ? 0 : (Number(fields.zeroToSixtyMph) || 5.2),
      topSpeedMph: isManualCapture ? 0 : (Number(fields.topSpeedMph) || 155),
      estimatedPriceUsd: isManualCapture ? 0 : (Number(fields.estimatedPriceUsd) || 50000),
      engineType: String(fields.engineType || (isManualCapture ? 'Logged via Live Camera' : 'Internal Combustion / Hybrid')),
      drivetrain: String(fields.drivetrain || (isManualCapture ? 'Photo Capture' : 'AWD')),
      description: String(fields.description || (isManualCapture ? 'Captured directly from Auto Spotter browser camera.' : 'Identified real-world sighting.')),
      trivia: String(fields.trivia || 'Saved to local Garage & Radar.'),
      antiCheatDetails: String(fields.antiCheatDetails || 'Captured directly in Auto Spotter.'),
      locationName: coords.label,
      lat: coords.lat || null,
      lng: coords.lng || null,
      timestamp: Date.now(),
      imageDataUrl: storedPhotoUrl
    };

    state.wallet.snapsUsedToday += 1;
    state.wallet.coinBalance += coinsAwarded;
    state.garage.unshift(car);
    state.pendingImageDataUrl = null;
    state.capturedFrameDataUrl = null;
    persistState();

    renderAll();
    renderTrophyDialog(car, coinsAwarded);
  }

  function openCaptureLogModal(captureDataUrl) {
    state.capturedFrameDataUrl = captureDataUrl;
    document.getElementById('capturePreviewImg').src = captureDataUrl;
    document.getElementById('captureYearInput').value = String(new Date().getFullYear());
    document.getElementById('captureMakeInput').value = '';
    document.getElementById('captureModelInput').value = '';
    document.getElementById('captureTrimInput').value = '';
    openModal('captureLogModal');
    setTimeout(() => document.getElementById('captureMakeInput').focus(), 40);
  }

  async function runRealCaptureScan() {
    if (state.isAnalyzing) return;

    if (remainingSnaps() <= 0) {
      openModal('passShopModal');
      return;
    }

    let captureDataUrl = state.pendingImageDataUrl;
    if (!captureDataUrl) {
      const videoEl = document.getElementById('spotVideo');
      if (state.cameraStream && videoEl.videoWidth > 0) {
        captureDataUrl = resizeImageToJpeg(videoEl, 1080, 0.85);
      } else {
        await ensureCameraStarted(true);
        return;
      }
    }

    const now = Date.now();
    if (now - state.lastScanAt < SCAN_COOLDOWN_MS) {
      const waitSec = Math.ceil((SCAN_COOLDOWN_MS - (now - state.lastScanAt)) / 1000);
      showToast(`Cooldown active — wait ${waitSec}s before capturing again.`);
      return;
    }

    state.lastScanAt = now;
    state.isAnalyzing = true;
    renderSpotTab();

    const overlay = document.getElementById('spotAnalyzingOverlay');
    const caption = document.getElementById('spotAnalyzingText');
    overlay.hidden = false;
    caption.textContent = 'Processing captured vehicle frame...';

    try {
      const base64 = captureDataUrl.split(',')[1];
      const parsed = await tryOptionalHostScan(base64);
      overlay.hidden = true;
      state.isAnalyzing = false;
      renderSpotTab();

      if (!parsed) {
        openCaptureLogModal(captureDataUrl);
        return;
      }

      if (!parsed.isCar) {
        renderDiagnosticDialog('No Vehicle Detected', parsed.antiCheatDetails || 'Point your camera clearly at a car or upload a car photograph.', parsed.detectionFlags || ['No motor vehicle recognized']);
        return;
      }

      if (!parsed.isRealPhoto) {
        renderDiagnosticDialog('Anti-Cheat Rejection', parsed.antiCheatDetails || 'Screen captures, printed photos, and scale models are rejected without spending a snap.', parsed.detectionFlags || [parsed.antiCheatVerdict || 'Non-authentic capture']);
        return;
      }

      await saveCarSpotRecord(parsed, captureDataUrl, false);
    } catch {
      overlay.hidden = true;
      state.isAnalyzing = false;
      renderSpotTab();
      openCaptureLogModal(captureDataUrl);
    }
  }

  // ==================== DIALOGS & MODALS ====================
  function openModal(id) {
    const el = document.getElementById(id);
    if (el) el.hidden = false;
  }

  function closeModal(id) {
    const el = document.getElementById(id);
    if (el) el.hidden = true;
  }

  function openControlsModal(notice) {
    document.getElementById('spotterNameInput').value = state.profile.username;
    const noticeBox = document.getElementById('controlsNoticeBox');
    if (notice) {
      noticeBox.textContent = notice;
      noticeBox.hidden = false;
    } else {
      noticeBox.hidden = true;
    }
    populateCameraDevices();
    openModal('controlsModal');
  }

  function renderDiagnosticDialog(title, details, flags) {
    const body = document.getElementById('trophyDialogBody');
    body.innerHTML = `
      <div style="display:flex; flex-direction:column; align-items:center; text-align:center; gap:8px;">
        <span style="color:var(--red);">${ICONS.alert}</span>
        <div class="kicker" style="color:var(--red);">Scan Feedback</div>
        <h2 class="sheet-title">${escapeHtml(title)}</h2>
        <p class="field-hint" style="font-size:13px; color:var(--ink-secondary);">${escapeHtml(details)}</p>
      </div>
      <div class="card-divider"></div>
      <div style="display:flex; flex-direction:column; gap:4px;">
        <div class="section-label">Details</div>
        ${(flags || []).map((f) => `<div style="font-size:12px; color:var(--red);">&bull; ${escapeHtml(f)}</div>`).join('')}
      </div>
      <button class="btn-primary-tactile" id="closeDiagnosticBtn" type="button" style="width:100%;">Back to Camera</button>
    `;
    document.getElementById('closeDiagnosticBtn').addEventListener('click', () => {
      closeModal('trophyModal');
      renderSpotTab();
    });
    openModal('trophyModal');
  }

  function renderTrophyDialog(car, coinsAwarded) {
    const tier = RARITY_TIERS[car.rarityTierKey] || RARITY_TIERS.COMMON;
    const body = document.getElementById('trophyDialogBody');
    const specsGrid = car.isManualCapture
      ? `
        <div class="spec-grid-2x2">
          <div class="spec-cell"><div class="spec-cell-title">Capture Source</div><div class="spec-cell-value">Live Camera</div></div>
          <div class="spec-cell"><div class="spec-cell-title">Spot Reward</div><div class="spec-cell-value">+${coinsAwarded} Coins</div></div>
        </div>
      `
      : `
        <div class="spec-grid-2x2">
          <div class="spec-cell"><div class="spec-cell-title">Horsepower</div><div class="spec-cell-value">${car.horsepower} HP</div></div>
          <div class="spec-cell"><div class="spec-cell-title">0-60 MPH</div><div class="spec-cell-value">${car.zeroToSixtyMph}s</div></div>
          <div class="spec-cell"><div class="spec-cell-title">Top Speed</div><div class="spec-cell-value">${car.topSpeedMph} MPH</div></div>
          <div class="spec-cell"><div class="spec-cell-title">Est. Price</div><div class="spec-cell-value">${formatUsd(car.estimatedPriceUsd)}</div></div>
        </div>
      `;
    body.innerHTML = `
      <div style="display:flex; justify-content:space-between; align-items:center; gap:12px;">
        <div>
          <div class="kicker">${car.isManualCapture ? 'Spot Logged' : 'Trophy Unlocked'}</div>
          <div style="font-size:15px; font-weight:700; color:${tier.color};">${escapeHtml(tier.label.toUpperCase())}</div>
        </div>
        <div style="text-align:right;">
          <div class="tnum" style="font-size:12px; font-weight:700;">+${car.pointsAwarded} PTS</div>
          <div class="tnum" style="font-size:11.5px; font-weight:700; color:var(--accent);">+${coinsAwarded} COINS</div>
        </div>
      </div>
      <div class="card-divider"></div>
      <img src="${escapeHtml(car.imageDataUrl)}" alt="${escapeHtml(car.make)} ${escapeHtml(car.model)}" style="width:100%; height:180px; object-fit:cover; border-radius:6px;">
      <div style="text-align:center;">
        <h2 class="sheet-title">${escapeHtml(car.year)} ${escapeHtml(car.make)} ${escapeHtml(car.model)}</h2>
        <p class="field-hint">${escapeHtml(car.trim)} &bull; ${escapeHtml(car.antiCheatDetails)}</p>
      </div>
      ${specsGrid}
      <p class="field-hint">${escapeHtml(car.description)} (${escapeHtml(car.locationName)}${car.isManualCapture ? '' : '. Specs are AI-estimated.'})</p>
      <button class="btn-primary-tactile" id="collectTrophyBtn" type="button" style="width:100%;">Add to Trophy Garage</button>
    `;
    document.getElementById('collectTrophyBtn').addEventListener('click', () => {
      closeModal('trophyModal');
      switchTab('garage');
    });
    openModal('trophyModal');
  }

  function openCarDetailModal(carId) {
    const car = state.garage.find((c) => c.id === carId);
    if (!car) return;
    const tier = RARITY_TIERS[car.rarityTierKey] || RARITY_TIERS.COMMON;
    const body = document.getElementById('carDetailBody');
    const detailSpecs = car.isManualCapture
      ? `
        <div class="spec-grid-2x2">
          <div class="spec-cell"><div class="spec-cell-title">Capture Mode</div><div class="spec-cell-value">Camera Spot</div></div>
          <div class="spec-cell"><div class="spec-cell-title">Location</div><div class="spec-cell-value">${escapeHtml(car.locationName)}</div></div>
        </div>
      `
      : `
        <div class="spec-grid-2x2">
          <div class="spec-cell"><div class="spec-cell-title">Horsepower</div><div class="spec-cell-value">${car.horsepower} HP</div></div>
          <div class="spec-cell"><div class="spec-cell-title">0-60 MPH</div><div class="spec-cell-value">${car.zeroToSixtyMph}s</div></div>
          <div class="spec-cell"><div class="spec-cell-title">Top Speed</div><div class="spec-cell-value">${car.topSpeedMph} MPH</div></div>
          <div class="spec-cell"><div class="spec-cell-title">Est. MSRP</div><div class="spec-cell-value">${formatUsd(car.estimatedPriceUsd)}</div></div>
        </div>
      `;
    body.innerHTML = `
      <div class="sheet-header">
        <div>
          <div class="kicker" style="color:${tier.color};">${escapeHtml(tier.label)} &bull; ${car.rarityScore}/100</div>
          <div class="tnum" style="font-size:12px; font-weight:700; color:var(--ink-muted);">+${car.pointsAwarded} PTS</div>
        </div>
        <button class="icon-btn" type="button" data-close-modal="carDetailModal" aria-label="Close detail">${ICONS.close}</button>
      </div>
      <img src="${escapeHtml(car.imageDataUrl)}" alt="${escapeHtml(car.make)} ${escapeHtml(car.model)}" style="width:100%; height:190px; object-fit:cover; border-radius:6px;">
      <div>
        <h2 class="sheet-title" id="detailCarTitle">${escapeHtml(car.year)} ${escapeHtml(car.make)} ${escapeHtml(car.model)}</h2>
        <p class="field-hint">${escapeHtml(car.trim)} &bull; ${escapeHtml(car.locationName)}</p>
      </div>
      ${detailSpecs}
      <div class="card-divider"></div>
      <div>
        <div class="section-label">${car.isManualCapture ? 'Capture Notes' : 'Engine Specification'}</div>
        <p style="margin:6px 0 0; font-size:13px; font-weight:600;">${escapeHtml(car.engineType)} &bull; ${escapeHtml(car.drivetrain)}</p>
        <p class="field-hint" style="margin-top:6px;">${escapeHtml(car.description)}</p>
      </div>
      <div class="modal-actions-stack">
        <button class="btn-primary-tactile" id="detailShareBtn" type="button" style="width:100%;">Share Spot Card</button>
        <button class="btn-ghost danger" id="detailDeleteBtn" type="button" style="width:100%;">Remove from Garage</button>
      </div>
    `;
    document.getElementById('detailShareBtn').addEventListener('click', () => {
      const shareText = `I spotted a ${car.year} ${car.make} ${car.model} with Auto Spotter!`;
      if (navigator.share) {
        navigator.share({ title: 'Auto Spotter', text: shareText }).catch(() => {});
      } else if (navigator.clipboard) {
        navigator.clipboard.writeText(shareText).then(() => showToast('Spot summary copied to clipboard.')).catch(() => {});
      }
    });
    document.getElementById('detailDeleteBtn').addEventListener('click', () => {
      state.garage = state.garage.filter((c) => c.id !== car.id);
      persistState();
      closeModal('carDetailModal');
      renderAll();
      showToast('Removed vehicle from garage.');
    });
    openModal('carDetailModal');
  }

  function renderPassShopModal() {
    const rem = remainingSnaps();
    const limit = totalDailyLimit();
    document.getElementById('sheetCoinBalance').textContent = `${state.wallet.coinBalance} Coins`;
    document.getElementById('sheetSnapsLabel').textContent = `${rem} / ${limit} left today`;
    document.getElementById('sheetSnapsFill').style.width = `${limit > 0 ? Math.round((rem / limit) * 100) : 0}%`;

    const msgBox = document.getElementById('shopMessageBox');
    msgBox.hidden = !state.shopMessage;
    if (state.shopMessage) msgBox.textContent = state.shopMessage;

    document.getElementById('boosterPacksList').innerHTML = BOOSTER_PACKS.map((p) => {
      const canAfford = state.wallet.coinBalance >= p.coinCost;
      return `
        <div class="social-card" style="padding:12px 14px; flex-direction:row; align-items:center; justify-content:space-between;">
          <div>
            <div style="font-size:13.5px; font-weight:700;">${escapeHtml(p.title)}</div>
            <div class="field-hint">${escapeHtml(p.subtitle)}</div>
          </div>
          <button class="btn-ghost" type="button" data-buy-pack="${p.id}" ${canAfford ? '' : 'disabled'}>${p.coinCost} Coins</button>
        </div>
      `;
    }).join('');
  }

  function renderCommunity() {
    const totalXp = state.garage.reduce((s, c) => s + (Number(c.pointsAwarded) || 0), 0);
    const rarest = state.garage.reduce((best, c) => (!best || (c.rarityScore || 0) > (best.rarityScore || 0) ? c : best), null);
    document.getElementById('communityLeaderboardList').innerHTML = `
      <div class="leaderboard-row is-you">
        <div style="display:flex; align-items:center; gap:10px; min-width:0;">
          <span class="lb-rank tnum">#1</span>
          <div class="avatar-circle">${escapeHtml((state.profile.username[0] || 'S').toUpperCase())}</div>
          <div class="person-meta">
            <div class="person-name">${escapeHtml(state.profile.username)}</div>
            <div class="person-sub tnum">${escapeHtml(deriveHandle(state.profile.username))} &bull; ${state.garage.length} cars${rarest ? ` &bull; Best: ${escapeHtml(rarest.make)} ${escapeHtml(rarest.model)}` : ''}</div>
          </div>
        </div>
        <span class="lb-metric tnum">${totalXp} pts</span>
      </div>
      <div class="empty-card" style="margin:4px 0 0; max-width:none;">
        <p>Global multi-user standings and verified spotter search run on Cloud Firestore in the Auto Spotter Android app.</p>
      </div>
    `;
  }

  function renderAll() {
    renderTopWalletAndProfile();
    renderGarage();
    renderRadar();
    renderCommunity();
    renderSpotTab();
  }

  // ==================== EVENT LISTENERS ====================
  function bindEvents() {
    document.addEventListener('click', (e) => {
      const navTarget = e.target.closest('[data-nav]');
      if (navTarget) {
        e.preventDefault();
        switchTab(navTarget.getAttribute('data-nav'));
        return;
      }

      const closeId = e.target.closest('[data-close-modal]')?.getAttribute('data-close-modal');
      if (closeId) {
        closeModal(closeId);
        return;
      }

      if (e.target.classList.contains('modal-backdrop')) {
        e.target.hidden = true;
        return;
      }

      const brandBtn = e.target.closest('[data-brand]');
      if (brandBtn) {
        state.brandFilter = brandBtn.getAttribute('data-brand');
        renderGarage();
        return;
      }

      const tierBtn = e.target.closest('[data-tier]');
      if (tierBtn) {
        const val = tierBtn.getAttribute('data-tier');
        state.tierFilter = val === 'ALL' ? null : val;
        renderGarage();
        return;
      }

      const rTierBtn = e.target.closest('[data-rtier]');
      if (rTierBtn) {
        const val = rTierBtn.getAttribute('data-rtier');
        state.radarTier = val === 'ALL' ? null : val;
        renderRadar();
        return;
      }

      const shareBtn = e.target.closest('[data-share-car]');
      if (shareBtn) {
        e.stopPropagation();
        const car = state.garage.find((c) => c.id === shareBtn.getAttribute('data-share-car'));
        if (car) {
          const text = `Spotted a ${car.year} ${car.make} ${car.model} on Auto Spotter!`;
          if (navigator.clipboard) navigator.clipboard.writeText(text).then(() => showToast('Spot summary copied.')).catch(() => {});
        }
        return;
      }

      const card = e.target.closest('[data-car-id]');
      if (card) {
        openCarDetailModal(card.getAttribute('data-car-id'));
        return;
      }

      const radarPin = e.target.closest('[data-radar-id]');
      if (radarPin) {
        state.selectedRadarId = radarPin.getAttribute('data-radar-id');
        renderRadar();
        return;
      }

      const packBtn = e.target.closest('[data-buy-pack]');
      if (packBtn) {
        const pack = BOOSTER_PACKS.find((p) => p.id === packBtn.getAttribute('data-buy-pack'));
        if (pack && state.wallet.coinBalance >= pack.coinCost) {
          state.wallet.coinBalance -= pack.coinCost;
          state.wallet.extraSnapsToday += pack.extraSnaps;
          state.shopMessage = `Unlocked +${pack.extraSnaps} snaps for ${pack.coinCost} Coins.`;
          persistState();
          renderTopWalletAndProfile();
          renderPassShopModal();
          renderSpotTab();
        }
      }
    });

    const searchInput = document.getElementById('garageSearchInput');
    const searchClear = document.getElementById('garageSearchClear');
    searchInput.addEventListener('input', () => {
      state.searchQuery = searchInput.value;
      searchClear.hidden = !state.searchQuery;
      renderGarage();
    });
    searchClear.addEventListener('click', () => {
      state.searchQuery = '';
      searchInput.value = '';
      searchClear.hidden = true;
      renderGarage();
    });

    const sortBtn = document.getElementById('garageSortBtn');
    const sortMenu = document.getElementById('garageSortMenu');
    sortBtn.addEventListener('click', () => {
      sortMenu.hidden = !sortMenu.hidden;
    });
    sortMenu.addEventListener('click', (e) => {
      const opt = e.target.closest('[data-sort]');
      if (!opt) return;
      state.sortOrder = opt.getAttribute('data-sort');
      sortMenu.querySelectorAll('.sort-option').forEach((o) => o.classList.toggle('active', o === opt));
      sortMenu.hidden = true;
      renderGarage();
    });

    // Wallet & Settings triggers
    ['topWalletBtn', 'sideWalletBtn', 'spotQuotaBtn', 'profileOpenShopBtn', 'dockOpenShopBtn', 'modalOpenShopBtn'].forEach((id) => {
      const el = document.getElementById(id);
      if (el) el.addEventListener('click', () => {
        closeModal('controlsModal');
        state.shopMessage = null;
        renderPassShopModal();
        openModal('passShopModal');
      });
    });

    ['topSettingsBtn', 'sideSettingsBtn', 'spotMenuBtn', 'profileEditControlsBtn'].forEach((id) => {
      const el = document.getElementById(id);
      if (el) el.addEventListener('click', () => openControlsModal());
    });

    // Camera & Photo Upload controls
    document.getElementById('spotEnableCamBtn').addEventListener('click', () => {
      ensureCameraStarted(true);
    });
    document.getElementById('spotUploadInlineBtn').addEventListener('click', () => document.getElementById('carFileInput').click());
    document.getElementById('modalUploadBtn').addEventListener('click', () => {
      closeModal('controlsModal');
      switchTab('spot');
      document.getElementById('carFileInput').click();
    });
    document.getElementById('carFileInput').addEventListener('change', (e) => {
      if (e.target.files && e.target.files[0]) handleUploadedFile(e.target.files[0]);
      e.target.value = '';
    });

    const spotViewport = document.getElementById('spotViewport');
    spotViewport.addEventListener('dragover', (e) => e.preventDefault());
    spotViewport.addEventListener('drop', (e) => {
      e.preventDefault();
      if (e.dataTransfer?.files?.[0]) handleUploadedFile(e.dataTransfer.files[0]);
    });

    document.getElementById('shutterBtn').addEventListener('click', runRealCaptureScan);
    document.getElementById('modalTorchBtn').addEventListener('click', toggleTorch);
    document.getElementById('modalFlipBtn').addEventListener('click', () => {
      state.selectedDeviceId = '';
      state.facingMode = state.facingMode === 'environment' ? 'user' : 'environment';
      stopCamera();
      if (state.activeTab === 'spot') ensureCameraStarted(true);
      showToast(`Switched camera to ${state.facingMode === 'environment' ? 'rear' : 'front'}.`);
    });

    document.getElementById('modalResumeCameraBtn').addEventListener('click', () => {
      closeModal('controlsModal');
      switchTab('spot');
      stopCamera();
      ensureCameraStarted(true);
    });

    document.getElementById('controlsSaveBtn').addEventListener('click', () => {
      state.profile.username = document.getElementById('spotterNameInput').value.trim() || 'Spotter';
      const chosenDevice = document.getElementById('cameraDeviceSelect').value;
      if (chosenDevice !== state.selectedDeviceId) {
        state.selectedDeviceId = chosenDevice;
        stopCamera();
      }
      persistState();
      renderTopWalletAndProfile();
      renderCommunity();
      closeModal('controlsModal');
      if (state.activeTab === 'spot') ensureCameraStarted(true);
      showToast('Settings saved.');
    });

    // Capture Log Form (Key-free logging of live snapshot / uploaded photo)
    const closeCaptureRetake = () => {
      state.capturedFrameDataUrl = null;
      state.pendingImageDataUrl = null;
      closeModal('captureLogModal');
      if (state.activeTab === 'spot') ensureCameraStarted(true);
      renderSpotTab();
    };
    document.getElementById('captureRetakeBtn').addEventListener('click', closeCaptureRetake);
    document.getElementById('captureRetakeTopBtn').addEventListener('click', closeCaptureRetake);
    document.getElementById('captureDownloadBtn').addEventListener('click', () => {
      if (!state.capturedFrameDataUrl) return;
      const a = document.createElement('a');
      a.href = state.capturedFrameDataUrl;
      a.download = `auto-spotter-${Date.now()}.jpg`;
      a.click();
    });
    document.getElementById('captureLogForm').addEventListener('submit', async (e) => {
      e.preventDefault();
      if (!state.capturedFrameDataUrl) return;
      const year = Number(document.getElementById('captureYearInput').value) || new Date().getFullYear();
      const make = document.getElementById('captureMakeInput').value.trim();
      const model = document.getElementById('captureModelInput').value.trim();
      const trim = document.getElementById('captureTrimInput').value.trim();
      if (!make || !model) {
        showToast('Enter both vehicle make and model.');
        return;
      }
      const dataUrl = state.capturedFrameDataUrl;
      closeModal('captureLogModal');
      await saveCarSpotRecord({ year, make, model, trim }, dataUrl, true);
    });

    // Radar controls
    document.getElementById('radarModeToggle').addEventListener('click', () => {
      state.radarMode = state.radarMode === 'street' ? 'radar' : 'street';
      renderRadar();
    });
    document.getElementById('mapZoomIn').addEventListener('click', () => {
      state.radarZoom = Math.min(3, state.radarZoom + 0.4);
      renderRadar();
    });
    document.getElementById('mapZoomOut').addEventListener('click', () => {
      state.radarZoom = Math.max(0.6, state.radarZoom - 0.4);
      renderRadar();
    });
    document.getElementById('mapCenterBtn').addEventListener('click', () => {
      state.radarZoom = 1;
      renderRadar();
    });
    document.getElementById('radarGoSpotBtn').addEventListener('click', () => switchTab('spot'));
    document.getElementById('previewInspectBtn').addEventListener('click', () => {
      if (state.selectedRadarId) openCarDetailModal(state.selectedRadarId);
    });
    document.getElementById('previewCloseBtn').addEventListener('click', () => {
      state.selectedRadarId = null;
      renderRadar();
    });
    document.getElementById('friendsGoSpotBtn').addEventListener('click', () => switchTab('spot'));

    // Privacy & Clear Data
    document.getElementById('approxLocationToggle').addEventListener('change', (e) => {
      state.profile.approxLocation = e.target.checked;
      persistState();
      renderTopWalletAndProfile();
    });
    document.getElementById('deleteAccountBtn').addEventListener('click', () => openModal('deleteConfirmModal'));
    document.getElementById('confirmDeleteBtn').addEventListener('click', () => {
      Object.values(STORAGE_KEYS).forEach((k) => localStorage.removeItem(k));
      state.garage = [];
      state.wallet = {
        baseDailyLimit: DEFAULT_BASE_LIMIT,
        extraSnapsToday: 0,
        snapsUsedToday: 0,
        coinBalance: 0,
        dayKey: todayKey()
      };
      state.profile = { username: 'Spotter', approxLocation: true };
      state.selectedRadarId = null;
      state.pendingImageDataUrl = null;
      state.capturedFrameDataUrl = null;
      closeModal('deleteConfirmModal');
      renderAll();
      showToast('All local data cleared.');
    });
  }

  // ==================== INIT ====================
  bindEvents();
  renderAll();
  const initialHash = window.location.hash.replace('#', '');
  switchTab(VALID_TABS.includes(initialHash) ? initialHash : 'garage', false);
})();
