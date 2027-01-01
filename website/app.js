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

  const ILLINOIS_CITIES = ['All IL', 'Chicago', 'Naperville', 'Oak Brook', 'Evanston', 'Schaumburg', 'Hinsdale', 'Downers Grove'];

  // Real openly licensed street-capture photographs from Wikimedia Commons (verified HTTP 206 image/jpeg).
  const ILLINOIS_FEED_SPOTS = [
    {
      id: 'il_spot_gt3rs',
      make: 'Porsche',
      model: '911 GT3 RS',
      year: 2019,
      trim: '991.2 Weissach',
      rarityScore: 88,
      rarityTierKey: 'EPIC',
      pointsAwarded: 1056,
      horsepower: 520,
      zeroToSixtyMph: 3.0,
      topSpeedMph: 193,
      estimatedPriceUsd: 245000,
      engineType: '4.0L Flat-6 Naturally Aspirated',
      drivetrain: 'RWD • 7-Speed PDK',
      description: 'Caught parked near Randolph St right before evening rush hour. Clean street spec with rear aero intact.',
      city: 'Chicago',
      locationName: 'Chicago — West Loop, IL',
      lat: 41.88,
      lng: -87.65,
      spotterName: 'Marco D.',
      spotterHandle: '@marco_westloop',
      timeAgo: '14m ago',
      timestampOffsetMin: 14,
      isOwnSpot: false,
      isFeedSpot: true,
      imageDataUrl: 'https://upload.wikimedia.org/wikipedia/commons/thumb/a/aa/2019_Porsche_911_991_GT3_RS_%2824801%29.jpg/960px-2019_Porsche_911_991_GT3_RS_%2824801%29.jpg',
      photoCredit: 'Calreyn88',
      photoLicense: 'CC BY-SA 4.0',
      photoSourceUrl: 'https://commons.wikimedia.org/wiki/File:2019_Porsche_911_991_GT3_RS_(24801).jpg'
    },
    {
      id: 'il_spot_c8',
      make: 'Chevrolet',
      model: 'Corvette Stingray',
      year: 2020,
      trim: 'C8 Z51 Coupe',
      rarityScore: 68,
      rarityTierKey: 'RARE',
      pointsAwarded: 816,
      horsepower: 495,
      zeroToSixtyMph: 2.9,
      topSpeedMph: 194,
      estimatedPriceUsd: 78000,
      engineType: '6.2L LT2 V8',
      drivetrain: 'RWD • 8-Speed DCT',
      description: 'Pulled along Jefferson Ave near the riverwalk. Mid-engine stance stands out next to everyday commuters.',
      city: 'Naperville',
      locationName: 'Naperville — Downtown, IL',
      lat: 41.77,
      lng: -88.15,
      spotterName: 'Hannah K.',
      spotterHandle: '@hk_naperville',
      timeAgo: '42m ago',
      timestampOffsetMin: 42,
      isOwnSpot: false,
      isFeedSpot: true,
      imageDataUrl: 'https://upload.wikimedia.org/wikipedia/commons/thumb/e/e0/2020_Chevrolet_Corvette_C8_Stingray.jpg/960px-2020_Chevrolet_Corvette_C8_Stingray.jpg',
      photoCredit: 'Oleg Yunakov',
      photoLicense: 'CC BY-SA 4.0',
      photoSourceUrl: 'https://commons.wikimedia.org/wiki/File:2020_Chevrolet_Corvette_C8_Stingray.jpg'
    },
    {
      id: 'il_spot_m3',
      make: 'BMW',
      model: 'M3',
      year: 2022,
      trim: 'G80 Competition',
      rarityScore: 64,
      rarityTierKey: 'RARE',
      pointsAwarded: 768,
      horsepower: 503,
      zeroToSixtyMph: 3.4,
      topSpeedMph: 180,
      estimatedPriceUsd: 82000,
      engineType: '3.0L S58 Twin-Turbo I6',
      drivetrain: 'RWD / M xDrive',
      description: 'Spotted outside the parking deck off 22nd St. Quick handheld shot walking back to the car.',
      city: 'Oak Brook',
      locationName: 'Oak Brook — Center Dr, IL',
      lat: 41.83,
      lng: -87.95,
      spotterName: 'Devon R.',
      spotterHandle: '@devon_dupage',
      timeAgo: '1h ago',
      timestampOffsetMin: 75,
      isOwnSpot: false,
      isFeedSpot: true,
      imageDataUrl: 'https://upload.wikimedia.org/wikipedia/commons/thumb/0/01/BMW_M3_%28G80%29_Miami_Metro_Area%2C_USA.jpg/960px-BMW_M3_%28G80%29_Miami_Metro_Area%2C_USA.jpg',
      photoCredit: 'OWS Photography',
      photoLicense: 'CC BY 4.0',
      photoSourceUrl: 'https://commons.wikimedia.org/wiki/File:BMW_M3_(G80)_Miami_Metro_Area,_USA.jpg'
    },
    {
      id: 'il_spot_mustang',
      make: 'Ford',
      model: 'Mustang GT',
      year: 2018,
      trim: '5.0 Fastback',
      rarityScore: 42,
      rarityTierKey: 'UNCOMMON',
      pointsAwarded: 504,
      horsepower: 460,
      zeroToSixtyMph: 4.2,
      topSpeedMph: 155,
      estimatedPriceUsd: 38000,
      engineType: '5.0L Coyote V8',
      drivetrain: 'RWD • 6-Speed Manual',
      description: 'Street parked right off Davis St after coffee. Classic V8 rumble pulling out of the block.',
      city: 'Evanston',
      locationName: 'Evanston — Davis St, IL',
      lat: 42.05,
      lng: -87.68,
      spotterName: 'Toby S.',
      spotterHandle: '@toby_northshore',
      timeAgo: '2h ago',
      timestampOffsetMin: 120,
      isOwnSpot: false,
      isFeedSpot: true,
      imageDataUrl: 'https://upload.wikimedia.org/wikipedia/commons/thumb/5/5d/2018_Ford_Mustang_GT_5.0_Front.jpg/960px-2018_Ford_Mustang_GT_5.0_Front.jpg',
      photoCredit: 'Vauxford',
      photoLicense: 'CC BY-SA 4.0',
      photoSourceUrl: 'https://commons.wikimedia.org/wiki/File:2018_Ford_Mustang_GT_5.0_Front.jpg'
    },
    {
      id: 'il_spot_supra',
      make: 'Toyota',
      model: 'GR Supra',
      year: 2020,
      trim: '3.0 Premium',
      rarityScore: 52,
      rarityTierKey: 'UNCOMMON',
      pointsAwarded: 624,
      horsepower: 382,
      zeroToSixtyMph: 3.9,
      topSpeedMph: 155,
      estimatedPriceUsd: 56000,
      engineType: '3.0L B58 Turbo I6',
      drivetrain: 'RWD • 8-Speed Auto',
      description: 'Seen idling by Golf Rd on the way to Woodfield. Clean factory lines under overcast skies.',
      city: 'Schaumburg',
      locationName: 'Schaumburg — Woodfield, IL',
      lat: 42.04,
      lng: -88.04,
      spotterName: 'Nadia P.',
      spotterHandle: '@nadia_nw_il',
      timeAgo: '3h ago',
      timestampOffsetMin: 185,
      isOwnSpot: false,
      isFeedSpot: true,
      imageDataUrl: 'https://upload.wikimedia.org/wikipedia/commons/thumb/a/ac/2020_Toyota_GR_Supra_3.0.jpg/960px-2020_Toyota_GR_Supra_3.0.jpg',
      photoCredit: 'Chelsea Jay',
      photoLicense: 'CC BY-SA 4.0',
      photoSourceUrl: 'https://commons.wikimedia.org/wiki/File:2020_Toyota_GR_Supra_3.0.jpg'
    },
    {
      id: 'il_spot_r8',
      make: 'Audi',
      model: 'R8 V10',
      year: 2011,
      trim: '5.2 FSI Quattro',
      rarityScore: 84,
      rarityTierKey: 'EPIC',
      pointsAwarded: 1008,
      horsepower: 525,
      zeroToSixtyMph: 3.7,
      topSpeedMph: 196,
      estimatedPriceUsd: 118000,
      engineType: '5.2L Naturally Aspirated V10',
      drivetrain: 'Quattro AWD',
      description: 'Clean first-gen R8 parked down First St near the train station. Getting rarer to see driven in IL.',
      city: 'Hinsdale',
      locationName: 'Hinsdale — First St, IL',
      lat: 41.80,
      lng: -87.93,
      spotterName: 'Samir B.',
      spotterHandle: '@samir_ilspots',
      timeAgo: '4h ago',
      timestampOffsetMin: 245,
      isOwnSpot: false,
      isFeedSpot: true,
      imageDataUrl: 'https://upload.wikimedia.org/wikipedia/commons/thumb/f/f0/Audi_R8_V10%2C_Bj._2011_%282011-08-13_322%29.JPG/960px-Audi_R8_V10%2C_Bj._2011_%282011-08-13_322%29.JPG',
      photoCredit: 'Lothar Spurzem',
      photoLicense: 'CC BY-SA 2.0 de',
      photoSourceUrl: 'https://commons.wikimedia.org/wiki/File:Audi_R8_V10,_Bj._2011_(2011-08-13_322).JPG'
    },
    {
      id: 'il_spot_gtr',
      make: 'Nissan',
      model: 'GT-R',
      year: 2021,
      trim: 'R35 Premium',
      rarityScore: 79,
      rarityTierKey: 'EPIC',
      pointsAwarded: 948,
      horsepower: 565,
      zeroToSixtyMph: 2.9,
      topSpeedMph: 196,
      estimatedPriceUsd: 121000,
      engineType: '3.8L VR38DETT Twin-Turbo V6',
      drivetrain: 'ATTESA E-TS AWD',
      description: 'Quick curbside snap near Main St before the rain rolled in. Subtle factory rear wing and quad tips.',
      city: 'Downers Grove',
      locationName: 'Downers Grove — Main St, IL',
      lat: 41.79,
      lng: -88.01,
      spotterName: 'Caleb M.',
      spotterHandle: '@caleb_dg',
      timeAgo: '6h ago',
      timestampOffsetMin: 360,
      isOwnSpot: false,
      isFeedSpot: true,
      imageDataUrl: 'https://upload.wikimedia.org/wikipedia/commons/thumb/e/e2/NISSAN_GT-R_%28R35%29_China_%282%29.jpg/960px-NISSAN_GT-R_%28R35%29_China_%282%29.jpg',
      photoCredit: 'Dinkun Chen',
      photoLicense: 'CC BY-SA 4.0',
      photoSourceUrl: 'https://commons.wikimedia.org/wiki/File:NISSAN_GT-R_(R35)_China_(2).jpg'
    },
    {
      id: 'il_spot_amggt',
      make: 'Mercedes-AMG',
      model: 'GT',
      year: 2025,
      trim: '63 4MATIC+',
      rarityScore: 82,
      rarityTierKey: 'EPIC',
      pointsAwarded: 984,
      horsepower: 577,
      zeroToSixtyMph: 3.1,
      topSpeedMph: 196,
      estimatedPriceUsd: 175000,
      engineType: '4.0L BiTurbo V8',
      drivetrain: '4MATIC+ AWD',
      description: 'Cruising past Armitage Ave right by the park. Long hood proportion is unmistakable in person.',
      city: 'Chicago',
      locationName: 'Chicago — Lincoln Park, IL',
      lat: 41.92,
      lng: -87.64,
      spotterName: 'Elena V.',
      spotterHandle: '@elena_lincolnpark',
      timeAgo: '8h ago',
      timestampOffsetMin: 480,
      isOwnSpot: false,
      isFeedSpot: true,
      imageDataUrl: 'https://upload.wikimedia.org/wikipedia/commons/thumb/a/ae/Mercedes_AMG_GT_2025.jpg/960px-Mercedes_AMG_GT_2025.jpg',
      photoCredit: 'Calreyn88',
      photoLicense: 'CC BY-SA 4.0',
      photoSourceUrl: 'https://commons.wikimedia.org/wiki/File:Mercedes_AMG_GT_2025.jpg'
    }
  ];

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
      activeTab: 'feed',
      garage,
      feedSearchQuery: '',
      feedCityFilter: 'All IL',
      feedTierFilter: null,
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
  const VALID_TABS = ['feed', 'garage', 'spot', 'radar', 'community'];

  function switchTab(tab, updateHash = true) {
    if (tab === 'friends') tab = 'feed';
    if (!VALID_TABS.includes(tab)) tab = 'feed';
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

    if (tab === 'feed') renderFeed();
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
    const spotQuota = document.getElementById('spotQuotaText');
    const profileWallet = document.getElementById('profileWalletLine');

    if (topWallet) topWallet.textContent = `${rem}/${limit} • ${coins} Coins`;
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

  // ==================== ILLINOIS FEED RENDER ====================
  function formatRelativeTime(timestamp) {
    const diffMin = Math.max(1, Math.floor((Date.now() - Number(timestamp || Date.now())) / 60000));
    if (diffMin < 60) return `${diffMin}m ago`;
    const diffHr = Math.floor(diffMin / 60);
    if (diffHr < 24) return `${diffHr}h ago`;
    return `${Math.floor(diffHr / 24)}d ago`;
  }

  function combinedFeedItems() {
    const ownItems = state.garage.map((car) => ({
      ...car,
      isOwnSpot: true,
      isFeedSpot: false,
      spotterName: state.profile.username,
      spotterHandle: deriveHandle(state.profile.username),
      city: (car.locationName || '').includes('Approx') ? 'Your Spot' : 'Illinois',
      timeAgo: formatRelativeTime(car.timestamp)
    }));
    return [...ownItems, ...ILLINOIS_FEED_SPOTS];
  }

  function findSpotById(carId) {
    const own = state.garage.find((c) => c.id === carId);
    if (own) return { ...own, isOwnSpot: true };
    return ILLINOIS_FEED_SPOTS.find((c) => c.id === carId) || null;
  }

  function bindLoadedImageStates(container) {
    if (!container) return;
    container.querySelectorAll('.car-photo-wrap img').forEach((img) => {
      if (img.complete && img.naturalWidth > 0) {
        img.classList.add('is-loaded');
      } else {
        img.addEventListener('load', () => img.classList.add('is-loaded'), { once: true });
        img.addEventListener('error', () => img.classList.add('is-loaded'), { once: true });
      }
    });
  }

  function renderFeed() {
    const allItems = combinedFeedItems();
    const citySet = new Set(ILLINOIS_FEED_SPOTS.map((c) => c.city));
    document.getElementById('feedCountSubtitle').textContent =
      `${allItems.length} candid street ${allItems.length === 1 ? 'capture' : 'captures'} across Illinois`;
    document.getElementById('feedCitiesCount').textContent = String(citySet.size);
    document.getElementById('feedOwnCount').textContent = String(state.garage.length);

    document.getElementById('feedCityChips').innerHTML = ILLINOIS_CITIES.map((city) => {
      const active = state.feedCityFilter === city;
      return `<button class="chip ${active ? 'active' : ''}" type="button" data-fcity="${escapeHtml(city)}">${escapeHtml(city)}</button>`;
    }).join('');

    document.getElementById('feedTierChips').innerHTML = [
      `<button class="chip ${!state.feedTierFilter ? 'active' : ''}" type="button" data-ftier="ALL">All Ranks</button>`,
      ...Object.values(RARITY_TIERS).map((tier) => {
        const active = state.feedTierFilter === tier.key;
        const style = active
          ? `background:${tier.color}; border-color:${tier.color};`
          : `color:${tier.color};`;
        return `<button class="chip ${active ? 'tier-active' : ''}" type="button" data-ftier="${tier.key}" style="${style}">${escapeHtml(tier.label)}</button>`;
      })
    ].join('');

    const q = state.feedSearchQuery.trim().toLowerCase();
    const filtered = allItems.filter((item) => {
      const matchesQ = !q ||
        `${item.year} ${item.make} ${item.model} ${item.trim} ${item.locationName} ${item.spotterHandle} ${item.description}`.toLowerCase().includes(q);
      const matchesCity = state.feedCityFilter === 'All IL' || item.city === state.feedCityFilter;
      const matchesTier = !state.feedTierFilter || item.rarityTierKey === state.feedTierFilter;
      return matchesQ && matchesCity && matchesTier;
    });

    const listEl = document.getElementById('feedCarList');
    if (filtered.length === 0) {
      listEl.innerHTML = `
        <div class="empty-card">
          <div class="empty-icon">${ICONS.car}</div>
          <h3>No Illinois spots match your filter</h3>
          <p>Reset city or rarity chips to browse recent street captures across Chicagoland.</p>
          <button class="btn-primary-tactile" id="emptyFeedResetBtn" type="button" style="width:100%;">Show All IL Spots</button>
        </div>
      `;
      document.getElementById('emptyFeedResetBtn').addEventListener('click', () => {
        state.feedSearchQuery = '';
        state.feedCityFilter = 'All IL';
        state.feedTierFilter = null;
        document.getElementById('feedSearchInput').value = '';
        document.getElementById('feedSearchClear').hidden = true;
        renderFeed();
      });
      return;
    }

    listEl.innerHTML = filtered.map((car) => {
      const tier = RARITY_TIERS[car.rarityTierKey] || RARITY_TIERS.COMMON;
      const avatarLetter = (car.spotterName || 'S')[0].toUpperCase();
      return `
        <article class="car-card tilt-card" data-car-id="${escapeHtml(car.id)}" tabindex="0">
          <div class="feed-header-row">
            <div class="feed-spotter">
              <span class="feed-avatar" aria-hidden="true">${escapeHtml(avatarLetter)}</span>
              <span class="feed-handle">${escapeHtml(car.spotterHandle)}</span>
              ${car.isOwnSpot ? '<span class="feed-badge-own">You</span>' : ''}
            </div>
            <span class="feed-time">${escapeHtml(car.timeAgo)}</span>
          </div>
          <div class="car-photo-wrap">
            <img src="${escapeHtml(car.imageDataUrl)}" alt="${escapeHtml(car.year)} ${escapeHtml(car.make)} ${escapeHtml(car.model)} spotted in ${escapeHtml(car.locationName)}" loading="lazy" referrerpolicy="no-referrer">
            <button class="share-fab" type="button" data-share-car="${escapeHtml(car.id)}" aria-label="Share ${escapeHtml(car.make)} ${escapeHtml(car.model)}">
              ${ICONS.share}
            </button>
          </div>
          <div class="car-card-body">
            <div>
              <div class="rarity-label-group" style="margin-bottom:4px;">
                <span class="rarity-tier-text" style="color:${tier.color};">${escapeHtml(tier.label)}</span>
                <span class="rarity-score-text">&bull; ${car.rarityScore}/100</span>
              </div>
              <h3 class="car-title">${escapeHtml(car.year)} ${escapeHtml(car.make)} ${escapeHtml(car.model)}</h3>
              <p class="car-trim">${escapeHtml(car.trim)}</p>
            </div>
            <p class="feed-note">${escapeHtml(car.description)}</p>
            <div class="feed-meta-footer">
              <div class="car-loc-row">${ICONS.pin}<span>${escapeHtml(car.locationName)}</span></div>
              <span class="pts-text">+${car.pointsAwarded} PTS</span>
            </div>
          </div>
        </article>
      `;
    }).join('');

    bindLoadedImageStates(listEl);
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
        <article class="car-card tilt-card" data-car-id="${escapeHtml(car.id)}" tabindex="0">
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
    bindLoadedImageStates(listEl);
  }

  // ==================== RADAR MAP (CHICAGOLAND VECTOR MAP + DISTANCE RINGS) ====================
  const RADAR_CENTER_LAT = 41.88;
  const RADAR_CENTER_LNG = -87.86;
  const MILES_PER_LAT = 69.0;
  const MILES_PER_LNG = 69.0 * Math.cos((RADAR_CENTER_LAT * Math.PI) / 180);

  // Geographic coordinates for Lake Michigan shoreline, Chicago River, major expressways, parks & suburbs
  const LAKE_SHORELINE = [
    [42.20, -87.80], [42.14, -87.74], [42.08, -87.69], [42.05, -87.67],
    [42.00, -87.66], [41.96, -87.64], [41.92, -87.625], [41.885, -87.61],
    [41.86, -87.605], [41.83, -87.595], [41.79, -87.575], [41.75, -87.54],
    [41.70, -87.51], [41.64, -87.45]
  ];

  const HIGHWAYS = [
    { id: 'I-90', label: 'I-90', labelAt: [42.03, -87.98], pts: [[42.14, -88.24], [42.07, -88.10], [42.04, -87.98], [41.99, -87.86], [41.96, -87.74], [41.885, -87.645], [41.79, -87.63], [41.71, -87.58], [41.66, -87.52]] },
    { id: 'I-94', label: 'I-94', labelAt: [42.09, -87.78], pts: [[42.20, -87.88], [42.12, -87.80], [42.06, -87.76], [41.99, -87.74], [41.93, -87.69], [41.885, -87.645], [41.78, -87.63], [41.68, -87.60], [41.58, -87.58]] },
    { id: 'I-294', label: 'I-294', labelAt: [41.94, -87.88], pts: [[42.19, -87.90], [42.09, -87.87], [42.00, -87.86], [41.91, -87.89], [41.83, -87.91], [41.76, -87.86], [41.68, -87.77], [41.62, -87.66]] },
    { id: 'I-88', label: 'I-88', labelAt: [41.81, -88.09], pts: [[41.87, -87.91], [41.83, -87.98], [41.81, -88.09], [41.80, -88.24], [41.79, -88.36]] },
    { id: 'I-55', label: 'I-55', labelAt: [41.76, -87.98], pts: [[41.86, -87.64], [41.82, -87.73], [41.79, -87.84], [41.76, -87.96], [41.72, -88.08], [41.66, -88.18]] },
    { id: 'I-355', label: 'I-355', labelAt: [41.95, -88.04], pts: [[42.08, -88.02], [41.99, -88.04], [41.90, -88.05], [41.81, -88.06], [41.72, -88.05], [41.64, -88.03]] },
    { id: 'I-290', label: 'I-290', labelAt: [41.87, -87.77], pts: [[42.05, -88.03], [41.98, -88.01], [41.91, -87.96], [41.87, -87.85], [41.87, -87.74], [41.875, -87.63]] }
  ];

  const WATERWAYS = [
    [[42.08, -87.86], [42.00, -87.85], [41.92, -87.84], [41.84, -87.83], [41.76, -87.88], [41.69, -87.98]],
    [[41.98, -87.70], [41.94, -87.68], [41.90, -87.65], [41.886, -87.635], [41.886, -87.61]]
  ];

  const PARK_ZONES = [
    { lat: 41.93, lng: -87.635, rx: 0.9, ry: 2.2 }, // Lincoln Park
    { lat: 42.01, lng: -87.90, rx: 2.0, ry: 1.4 },  // Des Plaines Woods / O'Hare
    { lat: 41.81, lng: -87.92, rx: 1.4, ry: 1.0 },  // Fullersburg / Waterfall Glen
    { lat: 41.80, lng: -88.06, rx: 1.8, ry: 1.1 },  // Morton Arboretum
    { lat: 41.70, lng: -87.87, rx: 2.1, ry: 1.5 }   // Palos Preserves
  ];

  const MAP_CITIES = [
    { name: 'CHICAGO', lat: 41.885, lng: -87.635, major: true },
    { name: 'Evanston', lat: 42.055, lng: -87.69 },
    { name: 'Schaumburg', lat: 42.05, lng: -88.06 },
    { name: 'Arlington Hts', lat: 42.09, lng: -87.98 },
    { name: "O'Hare", lat: 41.98, lng: -87.90 },
    { name: 'Oak Brook', lat: 41.84, lng: -87.96 },
    { name: 'Hinsdale', lat: 41.795, lng: -87.93 },
    { name: 'Downers Grove', lat: 41.785, lng: -88.015 },
    { name: 'Naperville', lat: 41.765, lng: -88.155 },
    { name: 'Aurora', lat: 41.76, lng: -88.31 },
    { name: 'Oak Lawn', lat: 41.72, lng: -87.75 },
    { name: 'LAKE MICHIGAN', lat: 41.95, lng: -87.52, water: true }
  ];

  function milesFromCenter(lat, lng) {
    const dx = (lng - RADAR_CENTER_LNG) * MILES_PER_LNG;
    const dy = (RADAR_CENTER_LAT - lat) * MILES_PER_LAT;
    return Math.hypot(dx, dy);
  }

  function renderRadar() {
    const isRadarMode = state.radarMode === 'radar';
    document.getElementById('radarModeLabel').textContent = isRadarMode ? 'Map View' : 'Radar View';

    document.getElementById('radarTierChips').innerHTML = [
      `<button class="chip ${!state.radarTier ? 'active' : ''}" type="button" data-rtier="ALL">All Ranks</button>`,
      ...Object.values(RARITY_TIERS).map((tier) => {
        const active = state.radarTier === tier.key;
        const style = active ? `background:${tier.color}; border-color:${tier.color};` : `color:${tier.color};`;
        return `<button class="chip ${active ? 'tier-active' : ''}" type="button" data-rtier="${tier.key}" style="${style}">${escapeHtml(tier.label)}</button>`;
      })
    ].join('');

    const combined = [
      ...state.garage.map((c) => ({ ...c, isOwnSpot: true })),
      ...ILLINOIS_FEED_SPOTS
    ];
    const pinned = combined.filter((c) => {
      if (typeof c.lat !== 'number' || typeof c.lng !== 'number') return false;
      if (state.radarTier && c.rarityTierKey !== state.radarTier) return false;
      return true;
    });

    document.getElementById('radarCountLabel').textContent = `${pinned.length} ${pinned.length === 1 ? 'pin' : 'pins'} plotted`;
    document.getElementById('radarEmptyBanner').hidden = pinned.length > 0;

    const svgEl = document.getElementById('radarSvg');
    const canvasEl = document.getElementById('radarCanvas');
    const container = document.getElementById('radarPinsContainer');
    const w = canvasEl.clientWidth || 800;
    const h = canvasEl.clientHeight || 520;
    const cx = w / 2;
    const cy = h / 2;
    const minSide = Math.min(w, h);
    const pxPerMile = (minSide / 44) * state.radarZoom;

    const project = (lat, lng) => ({
      x: cx + (lng - RADAR_CENTER_LNG) * MILES_PER_LNG * pxPerMile,
      y: cy + (RADAR_CENTER_LAT - lat) * MILES_PER_LAT * pxPerMile
    });

    const ringStepMi = state.radarZoom >= 2.0 ? 2 : state.radarZoom >= 1.3 ? 3 : 5;
    const rings = [1, 2, 3, 4].map((i) => i * ringStepMi);
    const maxRangeMi = rings[rings.length - 1];
    document.getElementById('radarScaleLabel').textContent = `${maxRangeMi} mi range`;

    svgEl.setAttribute('viewBox', `0 0 ${w} ${h}`);

    const parts = [];
    // Base surface
    parts.push(`<rect x="0" y="0" width="${w}" height="${h}" fill="${isRadarMode ? '#FAFAFA' : '#F4F4F5'}"/>`);

    // Subtle lat/lng gridlines every 5 miles
    const gridLines = [];
    const maxMiX = Math.ceil((w / 2) / pxPerMile / 5) * 5;
    const maxMiY = Math.ceil((h / 2) / pxPerMile / 5) * 5;
    for (let mx = -maxMiX; mx <= maxMiX; mx += 5) {
      const gx = (cx + mx * pxPerMile).toFixed(1);
      gridLines.push(`<line x1="${gx}" y1="0" x2="${gx}" y2="${h}"/>`);
    }
    for (let my = -maxMiY; my <= maxMiY; my += 5) {
      const gy = (cy + my * pxPerMile).toFixed(1);
      gridLines.push(`<line x1="0" y1="${gy}" x2="${w}" y2="${gy}"/>`);
    }
    parts.push(`<g stroke="${isRadarMode ? '#E4E4E7' : '#E8E8EC'}" stroke-width="1">${gridLines.join('')}</g>`);

    // Lake Michigan polygon (extending to the right/east edge)
    const shorePts = LAKE_SHORELINE.map(([lat, lng]) => {
      const p = project(lat, lng);
      return `${p.x.toFixed(1)},${p.y.toFixed(1)}`;
    });
    const topShore = project(LAKE_SHORELINE[0][0], LAKE_SHORELINE[0][1]);
    const botShore = project(LAKE_SHORELINE[LAKE_SHORELINE.length - 1][0], LAKE_SHORELINE[LAKE_SHORELINE.length - 1][1]);
    const lakePoly = `${shorePts.join(' ')} ${w + 200},${botShore.y.toFixed(1)} ${w + 200},${topShore.y.toFixed(1)}`;
    parts.push(`<polygon points="${lakePoly}" fill="${isRadarMode ? 'rgba(51,92,129,0.06)' : '#E2E9F0'}" stroke="${isRadarMode ? 'rgba(51,92,129,0.28)' : '#B8C9DA'}" stroke-width="1.25"/>`);

    if (!isRadarMode) {
      // Subtle forest preserves / parks
      const parks = PARK_ZONES.map((z) => {
        const p = project(z.lat, z.lng);
        return `<ellipse cx="${p.x.toFixed(1)}" cy="${p.y.toFixed(1)}" rx="${(z.rx * pxPerMile).toFixed(1)}" ry="${(z.ry * pxPerMile).toFixed(1)}" fill="#E7ECE6"/>`;
      }).join('');
      parts.push(`<g opacity="0.9">${parks}</g>`);

      // Rivers
      const riverPaths = WATERWAYS.map((line) => {
        const d = line.map(([lat, lng], idx) => {
          const p = project(lat, lng);
          return `${idx === 0 ? 'M' : 'L'}${p.x.toFixed(1)} ${p.y.toFixed(1)}`;
        }).join(' ');
        return `<path d="${d}" fill="none" stroke="#CBD8E6" stroke-width="${Math.max(1.5, Math.min(3.5, pxPerMile * 0.14)).toFixed(1)}" stroke-linecap="round" stroke-linejoin="round"/>`;
      }).join('');
      parts.push(`<g>${riverPaths}</g>`);
    }

    // Major expressways (crisp road casing in Map view, subtle dashed vectors in Radar view)
    const hwySvg = HIGHWAYS.map((hw) => {
      const d = hw.pts.map(([lat, lng], idx) => {
        const p = project(lat, lng);
        return `${idx === 0 ? 'M' : 'L'}${p.x.toFixed(1)} ${p.y.toFixed(1)}`;
      }).join(' ');
      if (isRadarMode) {
        return `<path d="${d}" fill="none" stroke="rgba(113,113,122,0.24)" stroke-width="1.25" stroke-linecap="round" stroke-linejoin="round"/>`;
      }
      const lp = project(hw.labelAt[0], hw.labelAt[1]);
      return `
        <path d="${d}" fill="none" stroke="#D4D4D8" stroke-width="4.5" stroke-linecap="round" stroke-linejoin="round"/>
        <path d="${d}" fill="none" stroke="#FFFFFF" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"/>
        <g transform="translate(${lp.x.toFixed(1)}, ${lp.y.toFixed(1)})">
          <rect x="-15" y="-7.5" width="30" height="15" rx="3" fill="#FFFFFF" stroke="#D4D4D8" stroke-width="1"/>
          <text x="0" y="3" text-anchor="middle" font-size="8" font-weight="700" fill="#52525B">${hw.label}</text>
        </g>
      `;
    }).join('');
    parts.push(`<g>${hwySvg}</g>`);

    // City / landmark labels
    const citySvg = MAP_CITIES.map((c) => {
      const p = project(c.lat, c.lng);
      if (p.x < 16 || p.x > w - 16 || p.y < 16 || p.y > h - 16) return '';
      if (c.water) {
        return `<text x="${p.x.toFixed(1)}" y="${p.y.toFixed(1)}" text-anchor="middle" font-size="10" font-weight="700" letter-spacing="0.16em" fill="${isRadarMode ? 'rgba(51,92,129,0.42)' : '#6C849C'}">${c.name}</text>`;
      }
      if (c.major) {
        return `
          <circle cx="${p.x.toFixed(1)}" cy="${p.y.toFixed(1)}" r="3.5" fill="#18181B"/>
          <text x="${(p.x + 7).toFixed(1)}" y="${(p.y + 3).toFixed(1)}" font-size="10.5" font-weight="800" letter-spacing="0.06em" fill="#18181B">${c.name}</text>
        `;
      }
      return `
        <circle cx="${p.x.toFixed(1)}" cy="${p.y.toFixed(1)}" r="1.8" fill="#71717A"/>
        <text x="${(p.x + 5).toFixed(1)}" y="${(p.y + 3).toFixed(1)}" font-size="9" font-weight="600" fill="${isRadarMode ? '#71717A' : '#52525B'}">${c.name}</text>
      `;
    }).join('');
    parts.push(`<g>${citySvg}</g>`);

    // Radial compass spokes (every 30 deg in Radar mode, cardinal axes in Map view)
    const outerR = maxRangeMi * pxPerMile;
    const spokeAngles = isRadarMode ? [0, 30, 60, 90, 120, 150, 180, 210, 240, 270, 300, 330] : [0, 90, 180, 270];
    const spokeLines = spokeAngles.map((deg) => {
      const rad = (deg * Math.PI) / 180;
      const ex = cx + Math.sin(rad) * outerR;
      const ey = cy - Math.cos(rad) * outerR;
      const isCard = deg % 90 === 0;
      return `<line x1="${cx}" y1="${cy}" x2="${ex.toFixed(1)}" y2="${ey.toFixed(1)}" stroke="${isCard ? 'rgba(51,92,129,0.22)' : 'rgba(113,113,122,0.18)'}" stroke-width="1" ${isCard ? '' : 'stroke-dasharray="3 5"'}/>`;
    }).join('');
    parts.push(`<g>${spokeLines}</g>`);

    // Demarcated circular distance rings (5 mi, 10 mi, 15 mi, 20 mi...)
    const ringsSvg = rings.map((distMi, idx) => {
      const r = distMi * pxPerMile;
      const isMajor = idx % 2 === 1;
      const stroke = isRadarMode
        ? (isMajor ? 'rgba(51,92,129,0.52)' : 'rgba(51,92,129,0.32)')
        : (isMajor ? 'rgba(51,92,129,0.36)' : 'rgba(51,92,129,0.22)');
      const labelY = cy - r;
      const showTop = labelY > 24 && labelY < h - 24;
      const showRight = cx + r < w - 34;
      return `
        <circle cx="${cx}" cy="${cy}" r="${r.toFixed(1)}" fill="none" stroke="${stroke}" stroke-width="${isMajor ? 1.35 : 1}" ${isMajor ? '' : 'stroke-dasharray="5 5"'}/>
        ${showTop ? `
          <rect x="${(cx - 21).toFixed(1)}" y="${(labelY - 8).toFixed(1)}" width="42" height="15" rx="3" fill="rgba(255,255,255,0.90)" stroke="rgba(51,92,129,0.22)" stroke-width="0.75"/>
          <text x="${cx}" y="${(labelY + 3).toFixed(1)}" text-anchor="middle" font-size="9" font-weight="700" fill="#335C81">${distMi} mi</text>
        ` : ''}
        ${showRight && isRadarMode ? `
          <rect x="${(cx + r - 21).toFixed(1)}" y="${(cy - 8).toFixed(1)}" width="42" height="15" rx="3" fill="rgba(255,255,255,0.90)" stroke="rgba(51,92,129,0.22)" stroke-width="0.75"/>
          <text x="${(cx + r).toFixed(1)}" y="${(cy + 3).toFixed(1)}" text-anchor="middle" font-size="8.5" font-weight="700" fill="#335C81">${distMi} mi</text>
        ` : ''}
      `;
    }).join('');
    parts.push(`<g>${ringsSvg}</g>`);

    // Compass rose cardinal markers outside outer ring
    if (outerR > 60) {
      const cardOffset = outerR + 14;
      const cardinals = [
        { lbl: 'N', x: cx, y: Math.max(14, cy - cardOffset) },
        { lbl: 'S', x: cx, y: Math.min(h - 10, cy + cardOffset + 4) },
        { lbl: 'E', x: Math.min(w - 14, cx + cardOffset), y: cy + 3 },
        { lbl: 'W', x: Math.max(14, cx - cardOffset), y: cy + 3 }
      ];
      parts.push(`<g>${cardinals.map((c) => `<text x="${c.x.toFixed(1)}" y="${c.y.toFixed(1)}" text-anchor="middle" font-size="10" font-weight="800" fill="#335C81">${c.lbl}</text>`).join('')}</g>`);
    }

    // Subtle rotating sweep beam line in Radar view (flat, zero gradients)
    if (isRadarMode) {
      const sweepPts = [
        `${cx},${cy}`,
        `${cx},${(cy - outerR).toFixed(1)}`,
        `${(cx + Math.sin(0.22) * outerR).toFixed(1)},${(cy - Math.cos(0.22) * outerR).toFixed(1)}`
      ].join(' ');
      parts.push(`
        <g class="radar-sweep-group" style="transform-origin: ${cx}px ${cy}px;">
          <polygon points="${sweepPts}" fill="rgba(51,92,129,0.08)"/>
          <line x1="${cx}" y1="${cy}" x2="${cx}" y2="${(cy - outerR).toFixed(1)}" stroke="rgba(51,92,129,0.55)" stroke-width="1.5"/>
        </g>
      `);
    }

    svgEl.innerHTML = parts.join('');

    if (pinned.length === 0) {
      container.innerHTML = '';
      document.getElementById('sightingPreviewCard').hidden = true;
      return;
    }

    container.innerHTML = pinned.map((car) => {
      const tier = RARITY_TIERS[car.rarityTierKey] || RARITY_TIERS.COMMON;
      const p = project(car.lat, car.lng);
      const clampedX = Math.max(38, Math.min(w - 38, p.x));
      const clampedY = Math.max(92, Math.min(h - 92, p.y));
      const selected = state.selectedRadarId === car.id;
      return `
        <button class="map-pin-btn ${selected ? 'selected' : ''}" type="button" data-radar-id="${escapeHtml(car.id)}" style="left:${clampedX.toFixed(1)}px; top:${clampedY.toFixed(1)}px;">
          <span class="pin-dot" style="background:${selected ? '#FFFFFF' : tier.color};"></span>
          <span>${escapeHtml(car.model)}</span>
        </button>
      `;
    }).join('');

    const activePin = pinned.find((c) => c.id === state.selectedRadarId);
    const previewCard = document.getElementById('sightingPreviewCard');
    if (activePin) {
      const dist = milesFromCenter(activePin.lat, activePin.lng).toFixed(1);
      document.getElementById('previewImg').src = activePin.imageDataUrl;
      document.getElementById('previewTitle').textContent = `${activePin.year} ${activePin.make} ${activePin.model}`;
      document.getElementById('previewMeta').textContent = `${activePin.locationName} • ${dist} mi`;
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
    const car = findSpotById(carId);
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
    const attributionBlock = car.photoCredit
      ? `<p class="feed-photo-credit">Photo: <a href="${escapeHtml(car.photoSourceUrl || '#')}" target="_blank" rel="noopener noreferrer">${escapeHtml(car.photoCredit)}</a> (${escapeHtml(car.photoLicense || 'Wikimedia Commons')})</p>`
      : '';
    body.innerHTML = `
      <div class="sheet-header">
        <div>
          <div class="kicker" style="color:${tier.color};">${escapeHtml(tier.label)} &bull; ${car.rarityScore}/100</div>
          <div class="tnum" style="font-size:12px; font-weight:700; color:var(--ink-muted);">+${car.pointsAwarded} PTS${car.spotterHandle ? ` &bull; ${escapeHtml(car.spotterHandle)}` : ''}</div>
        </div>
        <button class="icon-btn" type="button" data-close-modal="carDetailModal" aria-label="Close detail">${ICONS.close}</button>
      </div>
      <img src="${escapeHtml(car.imageDataUrl)}" alt="${escapeHtml(car.make)} ${escapeHtml(car.model)}" referrerpolicy="no-referrer" style="width:100%; height:200px; object-fit:cover; border-radius:6px; background:var(--surface);">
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
        ${attributionBlock}
      </div>
      <div class="modal-actions-stack">
        <button class="btn-primary-tactile" id="detailShareBtn" type="button" style="width:100%;">Share Spot Card</button>
        ${car.isOwnSpot ? `<button class="btn-ghost danger" id="detailDeleteBtn" type="button" style="width:100%;">Remove from Garage</button>` : ''}
      </div>
    `;
    document.getElementById('detailShareBtn').addEventListener('click', () => {
      const shareText = `Spotted a ${car.year} ${car.make} ${car.model} in ${car.locationName} on Auto Spotter!`;
      if (navigator.share) {
        navigator.share({ title: 'Auto Spotter', text: shareText }).catch(() => {});
      } else if (navigator.clipboard) {
        navigator.clipboard.writeText(shareText).then(() => showToast('Spot summary copied to clipboard.')).catch(() => {});
      }
    });
    const delBtn = document.getElementById('detailDeleteBtn');
    if (delBtn) {
      delBtn.addEventListener('click', () => {
        state.garage = state.garage.filter((c) => c.id !== car.id);
        persistState();
        closeModal('carDetailModal');
        renderAll();
        showToast('Removed vehicle from garage.');
      });
    }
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

    // Build combined standings from Illinois Feed spotters + current user
    const byHandle = new Map();
    for (const spot of ILLINOIS_FEED_SPOTS) {
      const key = spot.spotterHandle.toLowerCase();
      const existing = byHandle.get(key);
      if (!existing) {
        byHandle.set(key, {
          name: spot.spotterName,
          handle: spot.spotterHandle,
          points: Number(spot.pointsAwarded) || 0,
          count: 1,
          bestSpot: spot,
          isYou: false
        });
      } else {
        existing.points += Number(spot.pointsAwarded) || 0;
        existing.count += 1;
        if ((spot.rarityScore || 0) > (existing.bestSpot.rarityScore || 0)) {
          existing.bestSpot = spot;
        }
      }
    }

    const entries = Array.from(byHandle.values());
    entries.push({
      name: state.profile.username,
      handle: deriveHandle(state.profile.username),
      points: totalXp,
      count: state.garage.length,
      bestSpot: rarest,
      isYou: true
    });

    entries.sort((a, b) => {
      if (b.points !== a.points) return b.points - a.points;
      return a.isYou ? -1 : b.isYou ? 1 : a.name.localeCompare(b.name);
    });

    document.getElementById('communityLeaderboardList').innerHTML = entries.map((entry, idx) => {
      const initial = (entry.name[0] || 'S').toUpperCase();
      const carLabel = entry.count === 1 ? '1 car' : `${entry.count} cars`;
      const bestText = entry.bestSpot ? ` &bull; Best: ${escapeHtml(entry.bestSpot.make)} ${escapeHtml(entry.bestSpot.model)}` : '';
      const clickableAttr = entry.bestSpot ? ` data-car-id="${escapeHtml(entry.bestSpot.id)}" tabindex="0" style="cursor:pointer;"` : '';
      return `
        <div class="leaderboard-row ${entry.isYou ? 'is-you' : ''}"${clickableAttr}>
          <div style="display:flex; align-items:center; gap:10px; min-width:0;">
            <span class="lb-rank tnum">#${idx + 1}</span>
            <div class="avatar-circle">${escapeHtml(initial)}</div>
            <div class="person-meta">
              <div class="person-name">${escapeHtml(entry.name)}${entry.isYou ? ' <span class="feed-badge-own">You</span>' : ''}</div>
              <div class="person-sub tnum">${escapeHtml(entry.handle)} &bull; ${carLabel}${bestText}</div>
            </div>
          </div>
          <span class="lb-metric tnum">${entry.points.toLocaleString('en-US')} pts</span>
        </div>
      `;
    }).join('') + `
      <p class="field-hint" style="padding:2px 4px;">Live cross-device cloud rankings sync via Cloud Firestore in the Auto Spotter Android app.</p>
    `;
  }

  function renderAll() {
    renderTopWalletAndProfile();
    renderFeed();
    renderGarage();
    renderRadar();
    renderCommunity();
    renderSpotTab();
  }

  // ==================== 3D CURSOR-POSITION CARD TILT ====================
  function bindCardTilt() {
    const finePointer = window.matchMedia('(pointer: fine)');
    const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)');
    let activeCard = null;
    let rafId = null;
    let nextTransform = '';

    const resetCard = (card) => {
      if (!card) return;
      card.classList.remove('is-tilting');
      card.style.transform = '';
    };

    document.addEventListener('pointermove', (e) => {
      if (e.pointerType === 'touch' || !finePointer.matches || reducedMotion.matches) return;
      const card = e.target.closest('.tilt-card');
      if (card !== activeCard) {
        resetCard(activeCard);
        activeCard = card;
      }
      if (!card) return;

      const rect = card.getBoundingClientRect();
      if (rect.width <= 0 || rect.height <= 0) return;
      const px = Math.max(0, Math.min(1, (e.clientX - rect.left) / rect.width));
      const py = Math.max(0, Math.min(1, (e.clientY - rect.top) / rect.height));
      const rotY = ((px - 0.5) * 11).toFixed(2);
      const rotX = ((0.5 - py) * 9).toFixed(2);

      card.classList.add('is-tilting');
      nextTransform = `perspective(900px) rotateX(${rotX}deg) rotateY(${rotY}deg) scale3d(1.01, 1.01, 1.01)`;

      if (!rafId) {
        rafId = window.requestAnimationFrame(() => {
          if (activeCard) activeCard.style.transform = nextTransform;
          rafId = null;
        });
      }
    }, { passive: true });

    document.addEventListener('pointerout', (e) => {
      if (!activeCard) return;
      const leaving = e.target.closest('.tilt-card');
      if (leaving === activeCard && (!e.relatedTarget || !activeCard.contains(e.relatedTarget))) {
        resetCard(activeCard);
        activeCard = null;
      }
    });

    window.addEventListener('blur', () => {
      resetCard(activeCard);
      activeCard = null;
    });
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

      const fCityBtn = e.target.closest('[data-fcity]');
      if (fCityBtn) {
        state.feedCityFilter = fCityBtn.getAttribute('data-fcity');
        renderFeed();
        return;
      }

      const fTierBtn = e.target.closest('[data-ftier]');
      if (fTierBtn) {
        const val = fTierBtn.getAttribute('data-ftier');
        state.feedTierFilter = val === 'ALL' ? null : val;
        renderFeed();
        return;
      }

      const shareBtn = e.target.closest('[data-share-car]');
      if (shareBtn) {
        e.stopPropagation();
        const car = findSpotById(shareBtn.getAttribute('data-share-car'));
        if (car) {
          const text = `Spotted a ${car.year} ${car.make} ${car.model} in ${car.locationName} on Auto Spotter!`;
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

    const feedSearchInput = document.getElementById('feedSearchInput');
    const feedSearchClear = document.getElementById('feedSearchClear');
    feedSearchInput.addEventListener('input', () => {
      state.feedSearchQuery = feedSearchInput.value;
      feedSearchClear.hidden = !state.feedSearchQuery;
      renderFeed();
    });
    feedSearchClear.addEventListener('click', () => {
      state.feedSearchQuery = '';
      feedSearchInput.value = '';
      feedSearchClear.hidden = true;
      renderFeed();
    });
    document.getElementById('feedSnapBtn').addEventListener('click', () => switchTab('spot'));

    // Wallet & Settings triggers
    ['topWalletBtn', 'spotQuotaBtn', 'profileOpenShopBtn', 'dockOpenShopBtn', 'modalOpenShopBtn'].forEach((id) => {
      const el = document.getElementById(id);
      if (el) el.addEventListener('click', () => {
        closeModal('controlsModal');
        state.shopMessage = null;
        renderPassShopModal();
        openModal('passShopModal');
      });
    });

    ['topSettingsBtn', 'spotMenuBtn', 'profileEditControlsBtn'].forEach((id) => {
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

  // ==================== BETA SIGN-IN PORTAL & REQUEST ACCESS ====================
  const BETA_CONTACT_EMAIL = 'arjunspatel8@gmail.com';
  const BETA_MAILTO_HREF = 'mailto:arjunspatel8@gmail.com?subject=Auto%20Spotter%20Beta%20Tester%20Access';

  function renderAuthStatus(el, text, isError, showMailLink) {
    if (!el) return;
    el.classList.toggle('is-error', Boolean(isError));
    el.textContent = '';
    el.appendChild(document.createTextNode(text));
    if (showMailLink) {
      el.appendChild(document.createTextNode(' '));
      const link = document.createElement('a');
      link.href = BETA_MAILTO_HREF;
      link.textContent = BETA_CONTACT_EMAIL;
      el.appendChild(link);
      el.appendChild(document.createTextNode('.'));
    }
    el.hidden = false;
  }

  function handleBetaLoginSubmit(formEl, emailEl, passwordEl, statusEl) {
    formEl.addEventListener('submit', (e) => {
      e.preventDefault();
      const identifier = (emailEl.value || '').trim();
      const pw = passwordEl.value || '';
      // Clear password field immediately; never store or log credentials in browser storage.
      passwordEl.value = '';

      if (!identifier) {
        renderAuthStatus(statusEl, 'Enter your email address or username.', true, false);
        emailEl.focus();
        return;
      }
      if (pw.length < 6) {
        renderAuthStatus(statusEl, 'Password must be at least 6 characters.', true, false);
        passwordEl.focus();
        return;
      }

      renderAuthStatus(
        statusEl,
        'Web sign-in is currently restricted to approved beta tester accounts. Request access by emailing',
        false,
        true
      );
    });
  }

  function bindAuthPortal() {
    const topSignInBtn = document.getElementById('topSignInBtn');
    if (topSignInBtn) {
      topSignInBtn.addEventListener('click', () => {
        const status = document.getElementById('modalLoginStatus');
        if (status) status.hidden = true;
        openModal('loginModal');
        setTimeout(() => document.getElementById('modalLoginEmail')?.focus(), 40);
      });
    }

    const inlineForm = document.getElementById('inlineLoginForm');
    if (inlineForm) {
      handleBetaLoginSubmit(
        inlineForm,
        document.getElementById('inlineLoginEmail'),
        document.getElementById('inlineLoginPassword'),
        document.getElementById('inlineLoginStatus')
      );
    }

    const modalForm = document.getElementById('modalLoginForm');
    if (modalForm) {
      handleBetaLoginSubmit(
        modalForm,
        document.getElementById('modalLoginEmail'),
        document.getElementById('modalLoginPassword'),
        document.getElementById('modalLoginStatus')
      );
    }

    const openBetaModal = () => {
      closeModal('loginModal');
      openModal('betaAccessModal');
    };
    document.getElementById('inlineBetaSignupBtn')?.addEventListener('click', openBetaModal);
    document.getElementById('modalBetaSignupBtn')?.addEventListener('click', openBetaModal);

    document.getElementById('copyBetaEmailBtn')?.addEventListener('click', () => {
      if (navigator.clipboard) {
        navigator.clipboard.writeText(BETA_CONTACT_EMAIL)
          .then(() => showToast('Beta access email copied.'))
          .catch(() => showToast(BETA_CONTACT_EMAIL));
      } else {
        showToast(BETA_CONTACT_EMAIL);
      }
    });
  }

  window.addEventListener('resize', () => {
    if (state.activeTab === 'radar') renderRadar();
  });

  // ==================== INIT ====================
  bindEvents();
  bindAuthPortal();
  bindCardTilt();
  renderAll();
  const initialHash = window.location.hash.replace('#', '');
  switchTab(VALID_TABS.includes(initialHash) ? initialHash : 'feed', false);
})();
