(() => {
  "use strict";

  // Harmonized Zinc + Single Muted Accent (#335C81) matching CarModels.kt
  const TIERS = {
    COMMON:    { label: "Common",    color: "#71717A", bg: "#F4F4F5", border: "#E4E4E7", coins: 10 },
    UNCOMMON:  { label: "Uncommon",  color: "#52525B", bg: "#F4F4F5", border: "#E4E4E7", coins: 20 },
    RARE:      { label: "Rare",      color: "#3F3F46", bg: "#F4F4F5", border: "#D4D4D8", coins: 35 },
    EXOTIC:    { label: "Exotic",    color: "#27272A", bg: "#F4F4F5", border: "#D4D4D8", coins: 60 },
    LEGENDARY: { label: "Legendary", color: "#335C81", bg: "#F0F4F8", border: "rgba(51,92,129,0.28)", coins: 100 }
  };

  // Uniform Lucide Stroke Icons (stroke-width="1.75")
  const ICONS = {
    star: `<svg class="lucide-icon" viewBox="0 0 24 24" aria-hidden="true"><polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/></svg>`,
    share: `<svg class="lucide-icon" viewBox="0 0 24 24" aria-hidden="true"><circle cx="18" cy="5" r="3"/><circle cx="6" cy="12" r="3"/><circle cx="18" cy="19" r="3"/><line x1="8.59" y1="13.51" x2="15.42" y2="17.49"/><line x1="15.41" y1="6.51" x2="8.59" y2="10.49"/></svg>`,
    zap: `<svg class="lucide-icon" viewBox="0 0 24 24" aria-hidden="true"><polygon points="13 2 3 14 12 14 11 22 21 10 12 10 13 2"/></svg>`,
    gauge: `<svg class="lucide-icon" viewBox="0 0 24 24" aria-hidden="true"><path d="m12 14 4-4"/><path d="M3.34 19a10 10 0 1 1 17.32 0"/></svg>`,
    pin: `<svg class="lucide-icon" viewBox="0 0 24 24" aria-hidden="true"><path d="M20 10c0 6-8 12-8 12s-8-6-8-12a8 8 0 0 1 16 0Z"/><circle cx="12" cy="10" r="3"/></svg>`,
    car: `<svg class="lucide-icon" viewBox="0 0 24 24" aria-hidden="true"><path d="M19 17h2c.6 0 1-.4 1-1v-3c0-.9-.7-1.7-1.5-1.9C18.7 10.6 16 10 16 10s-1.3-1.4-2.2-2.3c-.5-.4-1.1-.7-1.8-.7H5c-.6 0-1.1.4-1.4.9l-1.4 2.9A3.7 3.7 0 0 0 2 12v4c0 .6.4 1 1 1h2"/><circle cx="7" cy="17" r="2"/><path d="M9 17h6"/><circle cx="17" cy="17" r="2"/></svg>`,
    search: `<svg class="lucide-icon" viewBox="0 0 24 24" aria-hidden="true"><circle cx="11" cy="11" r="8"/><path d="m21 21-4.3-4.3"/></svg>`,
    users: `<svg class="lucide-icon" viewBox="0 0 24 24" aria-hidden="true"><path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M22 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/></svg>`,
    close: `<svg class="lucide-icon" viewBox="0 0 24 24" aria-hidden="true"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>`
  };

  const BOOSTER_PACKS = [
    { id: "snap_1", title: "+1 Spot Today",     subtitle: "One extra AI identification scan today", coins: 50,  snaps: 1, badge: null },
    { id: "snap_3", title: "+3 Spots Pack",     subtitle: "Ideal for weekend meets and car shows",  coins: 120, snaps: 3, badge: "POPULAR" },
    { id: "snap_8", title: "+8 Track Day Pack", subtitle: "Best value using earned Spot Coins",     coins: 250, snaps: 8, badge: "BEST VALUE" }
  ];

  const INITIAL_GARAGE = [
    {
      id: "porsche-gt3rs",
      year: 2024, make: "Porsche", model: "911 GT3 RS", trim: "Weissach Package",
      tier: "EXOTIC", rarityScore: 92, points: 920,
      hp: 518, zeroToSixty: "3.0s", topSpeed: 184, price: 241300,
      engine: "4.0L Flat-6", drivetrain: "RWD",
      location: "Santa Monica, CA", photo: "./assets/car_porsche.jpg",
      spottedAt: 1735689600000, mapX: 34, mapY: 56, distance: "0.4 mi away",
      isOwn: true, spotterName: "Alex Rivera"
    },
    {
      id: "ferrari-sf90",
      year: 2024, make: "Ferrari", model: "SF90 Stradale", trim: "Assetto Fiorano",
      tier: "LEGENDARY", rarityScore: 96, points: 960,
      hp: 986, zeroToSixty: "2.5s", topSpeed: 211, price: 524815,
      engine: "4.0L Twin-Turbo V8 Hybrid", drivetrain: "AWD",
      location: "Beverly Hills, CA", photo: "./assets/car_ferrari.jpg",
      spottedAt: 1735603200000, mapX: 64, mapY: 42, distance: "0.9 mi away",
      isOwn: true, spotterName: "Alex Rivera"
    },
    {
      id: "mclaren-750s",
      year: 2024, make: "McLaren", model: "750S", trim: "Spider",
      tier: "EXOTIC", rarityScore: 89, points: 890,
      hp: 740, zeroToSixty: "2.7s", topSpeed: 206, price: 345000,
      engine: "4.0L Twin-Turbo V8", drivetrain: "RWD",
      location: "Malibu, CA", photo: "./assets/car_mclaren.jpg",
      spottedAt: 1735516800000, mapX: 22, mapY: 38, distance: "1.3 mi away",
      isOwn: true, spotterName: "Alex Rivera"
    },
    {
      id: "nissan-gtr",
      year: 2024, make: "Nissan", model: "GT-R Nismo", trim: "Special Edition",
      tier: "RARE", rarityScore: 82, points: 820,
      hp: 600, zeroToSixty: "2.9s", topSpeed: 196, price: 221090,
      engine: "3.8L Twin-Turbo V6", drivetrain: "AWD",
      location: "Venice Beach, CA", photo: "./assets/car_nismo.jpg",
      spottedAt: 1735430400000, mapX: 46, mapY: 70, distance: "0.7 mi away",
      isOwn: true, spotterName: "Alex Rivera"
    },
    {
      id: "bmw-m3",
      year: 2024, make: "BMW", model: "M3 Competition", trim: "M xDrive",
      tier: "UNCOMMON", rarityScore: 68, points: 540,
      hp: 503, zeroToSixty: "3.4s", topSpeed: 180, price: 85900,
      engine: "3.0L Twin-Turbo I6", drivetrain: "AWD",
      location: "Culver City, CA", photo: "./assets/car_bmw.jpg",
      spottedAt: 1735344000000, mapX: 72, mapY: 66, distance: "1.6 mi away",
      isOwn: true, spotterName: "Alex Rivera"
    }
  ];

  const COMMUNITY_SIGHTINGS = [
    {
      id: "com-lambo",
      year: 2024, make: "Lamborghini", model: "Revuelto", trim: "V12 Plug-In Hybrid",
      tier: "LEGENDARY", rarityScore: 95, points: 950,
      hp: 1001, zeroToSixty: "2.5s", topSpeed: 217, price: 608358,
      engine: "6.5L V12 Hybrid", drivetrain: "AWD",
      location: "West Hollywood, CA", photo: "./assets/car_lamborghini.jpg",
      spottedAt: 1735699000000, mapX: 56, mapY: 29, distance: "1.1 mi away",
      isOwn: false, spotterName: "Maya Chen"
    },
    {
      id: "com-corvette",
      year: 2024, make: "Chevrolet", model: "Corvette Z06", trim: "3LZ Z07",
      tier: "RARE", rarityScore: 81, points: 790,
      hp: 670, zeroToSixty: "2.6s", topSpeed: 195, price: 142500,
      engine: "5.5L Flat-Plane V8", drivetrain: "RWD",
      location: "El Segundo, CA", photo: "./assets/car_corvette.jpg",
      spottedAt: 1735610000000, mapX: 28, mapY: 64, distance: "2.1 mi away",
      isOwn: false, spotterName: "Devon Brooks"
    },
    {
      id: "com-mustang",
      year: 2024, make: "Ford", model: "Mustang Dark Horse", trim: "Handling Pack",
      tier: "COMMON", rarityScore: 54, points: 360,
      hp: 500, zeroToSixty: "3.7s", topSpeed: 168, price: 63200,
      engine: "5.0L Coyote V8", drivetrain: "RWD",
      location: "Pasadena, CA", photo: "./assets/car_mustang.jpg",
      spottedAt: 1735520000000, mapX: 78, mapY: 50, distance: "2.8 mi away",
      isOwn: false, spotterName: "Liam Patel"
    }
  ];

  const SAMPLE_CAPTURE_POOL = [
    {
      id: "spot-bugatti",
      year: 2024, make: "Bugatti", model: "Chiron Super Sport", trim: "W16 Quad-Turbo",
      tier: "LEGENDARY", rarityScore: 99, points: 1000,
      hp: 1577, zeroToSixty: "2.4s", topSpeed: 273, price: 3900000,
      engine: "8.0L Quad-Turbo W16", drivetrain: "AWD",
      location: "Sunset Strip, CA", photo: "./assets/car_bugatti.jpg"
    },
    {
      id: "spot-audi",
      year: 2023, make: "Audi", model: "R8 V10 Performance", trim: "Quattro Coupe",
      tier: "EXOTIC", rarityScore: 87, points: 860,
      hp: 602, zeroToSixty: "3.1s", topSpeed: 205, price: 209700,
      engine: "5.2L Naturally Aspirated V10", drivetrain: "AWD",
      location: "Abbot Kinney, CA", photo: "./assets/car_audi.jpg"
    },
    {
      id: "spot-amg",
      year: 2024, make: "Mercedes-AMG", model: "GT 63 Coupe", trim: "Performance",
      tier: "RARE", rarityScore: 80, points: 780,
      hp: 577, zeroToSixty: "3.1s", topSpeed: 196, price: 175900,
      engine: "4.0L Biturbo V8", drivetrain: "AWD",
      location: "Century City, CA", photo: "./assets/car_mercedes.jpg"
    },
    {
      id: "spot-supra",
      year: 2024, make: "Toyota", model: "GR Supra", trim: "3.0 Premium",
      tier: "UNCOMMON", rarityScore: 64, points: 510,
      hp: 382, zeroToSixty: "3.9s", topSpeed: 155, price: 58900,
      engine: "3.0L Turbocharged I6", drivetrain: "RWD",
      location: "Downtown LA, CA", photo: "./assets/car_toyota.jpg"
    }
  ];

  const INITIAL_SPOTTERS = [
    { id: "u-maya",  name: "Maya Chen",    handle: "@maya_spots",  rankTitle: "Hypercar Scout", cars: 18, unique: 14, score: 4820, topCar: "Lamborghini Revuelto", hp: 1001, speed: 217, status: "FRIENDS",          photo: "./assets/car_lamborghini.jpg" },
    { id: "u-devon", name: "Devon Brooks", handle: "@devon_gt",    rankTitle: "Track Regular",  cars: 11, unique: 9,  score: 3640, topCar: "Corvette Z06",         hp: 670,  speed: 195, status: "FRIENDS",          photo: "./assets/car_corvette.jpg" },
    { id: "u-liam",  name: "Liam Patel",   handle: "@liam_v8",     rankTitle: "Street Spotter", cars: 9,  unique: 7,  score: 2980, topCar: "Mustang Dark Horse",   hp: 500,  speed: 168, status: "REQUEST_RECEIVED", photo: "./assets/car_mustang.jpg" },
    { id: "u-sofia", name: "Sofia Reyes",  handle: "@sofia_apex",  rankTitle: "Canyon Hunter",  cars: 7,  unique: 6,  score: 2410, topCar: "Audi R8 V10",          hp: 602,  speed: 205, status: "REQUEST_RECEIVED", photo: "./assets/car_audi.jpg" },
    { id: "u-noah",  name: "Noah Kim",     handle: "@noah_jdm",    rankTitle: "JDM Archivist",  cars: 6,  unique: 5,  score: 1890, topCar: "GR Supra 3.0",         hp: 382,  speed: 155, status: "NONE",             photo: "./assets/car_toyota.jpg" },
    { id: "u-zoe",   name: "Zoe Carter",   handle: "@zoe_exotics", rankTitle: "Weekend Cruiser",cars: 4,  unique: 4,  score: 1420, topCar: "AMG GT 63 Coupe",      hp: 577,  speed: 196, status: "REQUEST_SENT",     photo: "./assets/car_mercedes.jpg" }
  ];

  // App State (in-memory only, resets on refresh or Delete Account)
  const state = {
    activeTab: "garage",
    garage: structuredClone(INITIAL_GARAGE),
    communitySightings: structuredClone(COMMUNITY_SIGHTINGS),
    spotters: structuredClone(INITIAL_SPOTTERS),
    wallet: {
      coins: 150,
      remainingSnaps: 5,
      totalLimit: 5,
      baseLimit: 5
    },
    approxLocation: true,
    searchQuery: "",
    brandFilter: "All",
    tierFilter: null,
    sortOrder: "newest",
    radarMode: "map",
    mapLayer: "streets",
    radarScope: "ALL",
    radarTier: null,
    radarZoom: 1,
    selectedSightingId: null,
    sampleIndex: 0,
    isAnalyzing: false,
    torchOn: false,
    frontCam: false,
    lastCaptureMs: 0,
    friendsSection: "friends",
    communitySection: "standings",
    lbCategory: "POINTS",
    lbTimeframe: "ALL_TIME",
    playerSearch: "",
    shopMessage: null
  };

  // ==================== HELPERS ====================
  const $ = (id) => document.getElementById(id);

  function fmtMoney(n) {
    return "$" + Number(n || 0).toLocaleString("en-US");
  }

  function escapeHtml(str) {
    return String(str)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;")
      .replace(/'/g, "&#39;");
  }

  let toastTimer = null;
  function showToast(msg) {
    const el = $("toast");
    el.textContent = msg;
    el.hidden = false;
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => { el.hidden = true; }, 2600);
  }

  function openModal(id) {
    $(id).hidden = false;
  }

  function closeModal(id) {
    $(id).hidden = true;
  }

  function getUserStats() {
    const cars = state.garage.length;
    const unique = new Set(state.garage.map((c) => `${c.make} ${c.model}`)).size;
    const score = state.garage.reduce((sum, c) => sum + c.points, 0);
    const totalValue = state.garage.reduce((sum, c) => sum + c.price, 0);
    const topHp = state.garage.reduce((m, c) => Math.max(m, c.hp), 0);
    const topSpeed = state.garage.reduce((m, c) => Math.max(m, c.topSpeed), 0);
    const rarest = state.garage.reduce((best, c) => (!best || c.rarityScore > best.rarityScore ? c : best), null);
    return { cars, unique, score, totalValue, topHp, topSpeed, rarest };
  }

  function buildLeaderboard() {
    const me = getUserStats();
    const myEntry = {
      id: "me",
      name: "Alex Rivera",
      handle: "@alex_spots",
      rankTitle: "Apex Collector",
      cars: me.cars,
      unique: me.unique,
      score: me.score,
      topCar: me.rarest ? `${me.rarest.make} ${me.rarest.model}` : "No Spots Yet",
      hp: me.topHp,
      speed: me.topSpeed,
      isMe: true
    };
    const mult = state.lbTimeframe === "WEEK" ? 0.35 : state.lbTimeframe === "MONTH" ? 0.68 : 1;
    const entries = [myEntry, ...state.spotters.map((s) => ({ ...s, isMe: false }))].map((e) => ({
      ...e,
      score: state.lbTimeframe === "ALL_TIME" ? e.score : Math.max(100, Math.round(e.score * mult)),
      cars: state.lbTimeframe === "ALL_TIME" ? e.cars : Math.max(1, Math.round(e.cars * mult))
    }));

    entries.sort((a, b) => {
      switch (state.lbCategory) {
        case "CARS":   return b.cars - a.cars || b.score - a.score;
        case "UNIQUE": return b.unique - a.unique || b.score - a.score;
        case "HP":     return b.hp - a.hp || b.score - a.score;
        default:       return b.score - a.score;
      }
    });
    return entries.map((e, idx) => ({ ...e, rank: idx + 1 }));
  }

  function lbMetric(entry) {
    switch (state.lbCategory) {
      case "CARS":   return `${entry.cars} ${entry.cars === 1 ? "car" : "cars"}`;
      case "UNIQUE": return `${entry.unique} ${entry.unique === 1 ? "model" : "models"}`;
      case "HP":     return `${entry.hp} HP`;
      default:       return `${entry.score.toLocaleString()} pts`;
    }
  }

  function lbSubtitle(entry) {
    switch (state.lbCategory) {
      case "CARS":   return `${entry.handle} • ${entry.score.toLocaleString()} pts • ${entry.unique} models`;
      case "UNIQUE": return `${entry.handle} • ${entry.cars} cars • ${entry.score.toLocaleString()} pts`;
      case "HP":     return `${entry.handle} • ${entry.topCar}`;
      default:       return `${entry.handle} • ${entry.cars} cars • ${entry.topCar}`;
    }
  }

  // ==================== NAVIGATION & HEADER SYNC ====================
  function syncChrome() {
    const { coins, remainingSnaps, totalLimit } = state.wallet;
    $("topWalletText").textContent = `${coins} • ${remainingSnaps}/${totalLimit}`;
    $("spotQuotaText").textContent = `${remainingSnaps}/${totalLimit} SNAPS TODAY`;
    $("spotCoinsText").textContent = String(coins);
    $("spotQuotaBtn").classList.toggle("empty", remainingSnaps <= 0);
    $("spotLimitCard").hidden = remainingSnaps > 0;
    $("spotHintPill").hidden = remainingSnaps <= 0;
    $("quickRefillSnapBtn").hidden = coins < 50;

    $("sheetCoinBalance").textContent = `${coins} Coins`;
    $("sheetSnapsLabel").textContent = `${remainingSnaps} / ${totalLimit} left today`;
    const pct = totalLimit > 0 ? Math.min(100, Math.max(0, (remainingSnaps / totalLimit) * 100)) : 0;
    const fill = $("sheetSnapsFill");
    fill.style.width = `${pct}%`;
    fill.classList.toggle("red", remainingSnaps === 0);

    const incomingCount = state.spotters.filter((s) => s.status === "REQUEST_RECEIVED").length;
    const badge = $("navFriendsBadge");
    badge.textContent = String(incomingCount);
    badge.hidden = incomingCount === 0;
    const segBadge = $("requestsSegBadge");
    segBadge.textContent = String(incomingCount);
    segBadge.hidden = incomingCount === 0;

    const lb = buildLeaderboard();
    const myRank = lb.find((e) => e.isMe)?.rank || 1;
    const stats = getUserStats();
    $("profileRankLine").textContent = `@alex_spots • Rank #${myRank}`;
    $("profileWalletLine").textContent = `${remainingSnaps}/${totalLimit} snaps left • ${coins} Coins`;
    $("profileXpText").textContent = `${stats.score.toLocaleString()} TOTAL XP`;
    $("profileXpFill").style.width = `${((stats.score % 1000) / 10)}%`;
  }

  function switchTab(tab, updateHash = true) {
    const valid = ["garage", "radar", "spot", "friends", "community"];
    if (!valid.includes(tab)) tab = "garage";
    state.activeTab = tab;

    document.querySelectorAll(".tab-screen").forEach((sec) => {
      sec.classList.toggle("active", sec.id === `screen-${tab}`);
    });
    document.querySelectorAll(".bottom-nav .nav-item").forEach((btn) => {
      const isAct = btn.dataset.nav === tab;
      btn.classList.toggle("active", isAct);
      if (isAct) btn.setAttribute("aria-current", "page");
      else btn.removeAttribute("aria-current");
    });

    const main = $("appMain");
    main.classList.toggle("no-scroll", tab === "radar" || tab === "spot");
    main.scrollTop = 0;

    if (updateHash && location.hash !== `#${tab}`) {
      history.replaceState(null, "", `#${tab}`);
    }
    if (tab === "radar") renderRadar();
    if (tab === "friends") renderFriends();
    if (tab === "community") renderCommunity();
  }

  // ==================== GARAGE SCREEN ====================
  function renderGarage() {
    const stats = getUserStats();
    $("garageCountSubtitle").textContent = `${stats.cars} authenticated real-world ${stats.cars === 1 ? "sighting" : "sightings"}`;
    $("garageEstValue").textContent = fmtMoney(stats.totalValue);
    $("garageTotalPoints").textContent = `${stats.score.toLocaleString()} PTS`;
    $("garageRarestModel").textContent = stats.rarest ? stats.rarest.model : "None";
    $("garagePeakSpeed").textContent = `${stats.topSpeed} MPH`;

    const brands = ["All", "Porsche", "Ferrari", "McLaren", "Lamborghini", "Bugatti", "BMW", "Nissan", "Audi", "Mercedes-AMG", "Toyota"];
    $("garageBrandChips").innerHTML = brands.map((b) => `
      <button class="chip ${state.brandFilter === b ? "active-dark" : ""}" type="button" data-brand="${escapeHtml(b)}">${escapeHtml(b)}</button>
    `).join("");

    const tierHtml = [`<button class="chip tier-chip ${state.tierFilter === null ? "active-accent" : ""}" type="button" data-tier="">All Ranks</button>`];
    Object.entries(TIERS).forEach(([key, t]) => {
      const active = state.tierFilter === key;
      const style = active
        ? `background:${t.color}; border-color:${t.color}; color:#FFFFFF;`
        : `color:${t.color};`;
      tierHtml.push(`<button class="chip tier-chip" type="button" data-tier="${key}" style="${style}">${t.label}</button>`);
    });
    $("garageTierChips").innerHTML = tierHtml.join("");

    const q = state.searchQuery.trim().toLowerCase();
    const hasFilter = q.length > 0 || state.brandFilter !== "All" || state.tierFilter !== null;
    let list = state.garage.filter((c) => {
      const matchesBrand = state.brandFilter === "All" || c.make === state.brandFilter;
      const matchesTier = !state.tierFilter || c.tier === state.tierFilter;
      const hay = `${c.year} ${c.make} ${c.model} ${c.trim} ${c.location}`.toLowerCase();
      return matchesBrand && matchesTier && (!q || hay.includes(q));
    });

    list.sort((a, b) => {
      switch (state.sortOrder) {
        case "rarity": return b.rarityScore - a.rarityScore;
        case "points": return b.points - a.points;
        case "value":  return b.price - a.price;
        case "speed":  return b.topSpeed - a.topSpeed;
        default:       return b.spottedAt - a.spottedAt;
      }
    });

    const container = $("garageCarList");
    if (list.length === 0) {
      container.innerHTML = `
        <div class="empty-card">
          <div class="empty-icon">${ICONS.car}</div>
          <h3>${hasFilter ? "No matching vehicles" : "Your garage is empty"}</h3>
          <p>${hasFilter ? "Try clearing your search or tier filters to view your collection." : "Capture real vehicles in Spot to build your personal garage."}</p>
          <button class="btn-primary-pill" type="button" id="${hasFilter ? "emptyResetFilters" : "emptyGoSpot"}">
            ${hasFilter ? "Reset Filters" : "Spot a Car"}
          </button>
        </div>
      `;
      if (hasFilter) {
        $("emptyResetFilters").addEventListener("click", () => {
          state.searchQuery = "";
          state.brandFilter = "All";
          state.tierFilter = null;
          $("garageSearchInput").value = "";
          $("garageSearchClear").hidden = true;
          renderGarage();
        });
      } else {
        $("emptyGoSpot").addEventListener("click", () => switchTab("spot"));
      }
      return;
    }

    container.innerHTML = list.map((car) => {
      const t = TIERS[car.tier];
      return `
        <article class="car-card" data-car-id="${escapeHtml(car.id)}" role="button" tabindex="0" aria-label="Inspect ${escapeHtml(`${car.year} ${car.make} ${car.model}`)}">
          <div class="car-card-header" style="background:${t.bg};">
            <div class="rarity-label-group">
              <span style="color:${t.color}; display:inline-flex;">${ICONS.star}</span>
              <span class="rarity-tier-text" style="color:${t.color};">${t.label}</span>
              <span class="rarity-score-text tnum">&bull; ${car.rarityScore}/100</span>
            </div>
            <span class="pts-pill tnum">+${car.points} PTS</span>
          </div>
          <div class="car-photo-wrap">
            <img src="${escapeHtml(car.photo)}" alt="${escapeHtml(`${car.year} ${car.make} ${car.model}`)}" loading="lazy">
            <button class="card-share-btn" type="button" data-share-id="${escapeHtml(car.id)}" aria-label="Share ${escapeHtml(car.model)}">
              ${ICONS.share}
            </button>
          </div>
          <div class="car-card-body">
            <h2 class="car-title">${car.year} ${escapeHtml(car.make)} ${escapeHtml(car.model)}</h2>
            <p class="car-trim">${escapeHtml(car.trim)}</p>
            <div class="specs-row">
              <span class="mini-spec tnum">${ICONS.zap} ${car.hp} HP</span>
              <span class="mini-spec tnum">${ICONS.gauge} ${escapeHtml(car.zeroToSixty)} 0-60</span>
              <span class="mini-spec tnum">${ICONS.gauge} ${car.topSpeed} MPH</span>
            </div>
            <div class="car-location">
              ${ICONS.pin}
              <span>${escapeHtml(car.location)}</span>
            </div>
          </div>
        </article>
      `;
    }).join("");
  }

  function openCarDetail(car, canDelete = true) {
    const t = TIERS[car.tier];
    $("carDetailBody").innerHTML = `
      <div class="sheet-header">
        <div>
          <span class="tier-badge tnum" style="background:${t.bg}; color:${t.color}; border:1px solid ${t.border};">${t.label} &bull; ${car.rarityScore}/100</span>
          <h2 class="sheet-title" id="detailCarTitle" style="margin-top:6px;">${car.year} ${escapeHtml(car.make)} ${escapeHtml(car.model)}</h2>
          <p class="car-trim">${escapeHtml(car.trim)}</p>
        </div>
        <button class="circle-btn" type="button" data-close-modal="carDetailModal" aria-label="Close vehicle details" style="width:40px; height:40px;">${ICONS.close}</button>
      </div>
      <img class="detail-hero-photo" src="${escapeHtml(car.photo)}" alt="${escapeHtml(car.model)}">
      <div class="telemetry-grid">
        <div class="telemetry-cell"><div class="telemetry-label">Horsepower</div><div class="telemetry-value tnum">${car.hp} HP</div></div>
        <div class="telemetry-cell"><div class="telemetry-label">0&ndash;60 MPH</div><div class="telemetry-value tnum">${escapeHtml(car.zeroToSixty)}</div></div>
        <div class="telemetry-cell"><div class="telemetry-label">Top Speed</div><div class="telemetry-value tnum">${car.topSpeed} MPH</div></div>
        <div class="telemetry-cell"><div class="telemetry-label">Est. Market Value</div><div class="telemetry-value tnum">${fmtMoney(car.price)}</div></div>
        <div class="telemetry-cell"><div class="telemetry-label">Powertrain</div><div class="telemetry-value" style="font-size:12.5px;">${escapeHtml(car.engine)}</div></div>
        <div class="telemetry-cell"><div class="telemetry-label">Drivetrain</div><div class="telemetry-value">${escapeHtml(car.drivetrain)}</div></div>
      </div>
      <div class="car-location" style="margin-top:10px;">
        ${ICONS.pin}
        <span>${escapeHtml(car.location)} ${state.approxLocation ? "(~1.1 km rounded on public Radar)" : "(exact pin)"}</span>
      </div>
      <div class="ai-note">Vehicle specifications &amp; market estimates are AI-estimated in Auto Spotter.</div>
      <div style="display:flex; gap:8px; margin-top:12px;">
        <button class="btn-primary-pill" type="button" id="detailShareBtn" style="flex:1;">Share Spot Card</button>
        ${canDelete ? `<button class="btn-danger-pill" type="button" id="detailDeleteBtn">Remove</button>` : ""}
      </div>
    `;
    $("detailShareBtn").addEventListener("click", () => {
      showToast(`Shared ${car.year} ${car.make} ${car.model} (demo)`);
    });
    const delBtn = $("detailDeleteBtn");
    if (delBtn) {
      delBtn.addEventListener("click", () => {
        state.garage = state.garage.filter((c) => c.id !== car.id);
        if (state.selectedSightingId === car.id) state.selectedSightingId = null;
        closeModal("carDetailModal");
        renderGarage();
        renderRadar();
        syncChrome();
        showToast(`Removed ${car.model} from demo garage`);
      });
    }
    openModal("carDetailModal");
  }

  // ==================== RADAR / MAP SCREEN ====================
  function getFilteredSightings() {
    const all = [...state.garage, ...state.communitySightings];
    return all.filter((s) => {
      const okScope =
        state.radarScope === "ALL" ||
        (state.radarScope === "YOURS" && s.isOwn) ||
        (state.radarScope === "OTHERS" && !s.isOwn);
      const okTier = !state.radarTier || s.tier === state.radarTier;
      return okScope && okTier;
    });
  }

  function renderRadar() {
    const isRadar = state.radarMode === "radar";
    const canvas = $("radarCanvas");
    canvas.classList.toggle("radar-mode", isRadar);
    canvas.classList.toggle("satellite", !isRadar && state.mapLayer === "satellite");

    $("mapStreetLayer").style.display = !isRadar && state.mapLayer === "streets" ? "inline" : "none";
    $("mapSatLayer").style.display = !isRadar && state.mapLayer === "satellite" ? "inline" : "none";
    $("mapRadarLayer").style.display = isRadar ? "inline" : "none";
    $("radarModeLabel").textContent = isRadar ? "Map" : "Radar";
    $("radarControlsRight").style.display = isRadar ? "none" : "flex";
    $("mapLayerBtn").classList.toggle("active", state.mapLayer === "satellite");
    $("mapPinsLayer").style.transform = `scale(${state.radarZoom})`;
    $("radarPrivacyBadge").textContent = state.approxLocation ? "~1.1 km ON" : "Exact";

    const scopes = [
      { id: "ALL", label: "All Sightings" },
      { id: "YOURS", label: "Yours" },
      { id: "OTHERS", label: "Others" }
    ];
    $("radarScopeChips").innerHTML = scopes.map((s) => `
      <button class="chip ${state.radarScope === s.id ? "active-accent" : ""}" type="button" data-scope="${s.id}" style="min-height:30px; padding:4px 10px; font-size:11px;">${s.label}</button>
    `).join("");

    const tierHtml = [`<button class="chip tier-chip ${!state.radarTier ? "active-dark" : ""}" type="button" data-rtier="">All Tiers</button>`];
    Object.entries(TIERS).forEach(([k, t]) => {
      const act = state.radarTier === k;
      tierHtml.push(`<button class="chip tier-chip" type="button" data-rtier="${k}" style="${act ? `background:${t.color};border-color:${t.color};color:#fff;` : `color:${t.color};`}">${t.label}</button>`);
    });
    $("radarTierChips").innerHTML = tierHtml.join("");

    const sightings = getFilteredSightings();
    $("radarCountLabel").textContent = `${sightings.length} ${sightings.length === 1 ? "pin" : "pins"} nearby`;
    $("radarEmptyBanner").hidden = sightings.length > 0;

    $("radarPinsContainer").innerHTML = sightings.map((s) => {
      const t = TIERS[s.tier];
      const sel = state.selectedSightingId === s.id;
      return `
        <button class="map-pin ${sel ? "selected" : ""}" type="button" data-pin-id="${escapeHtml(s.id)}"
          style="left:${s.mapX}%; top:${s.mapY}%;">
          ${state.approxLocation && sel ? `<span class="map-pin-ring" aria-hidden="true"></span>` : ""}
          <span class="map-pin-dot" style="background:${t.color};"></span>
          <span>${escapeHtml(s.model.split(" ")[0])}</span>
        </button>
      `;
    }).join("");

    $("radarRecentStrip").innerHTML = sightings.slice(0, 12).map((s) => {
      const sel = state.selectedSightingId === s.id;
      return `
        <button class="recent-chip ${sel ? "selected" : ""}" type="button" data-chip-id="${escapeHtml(s.id)}">
          <img src="${escapeHtml(s.photo)}" alt="${escapeHtml(s.model)}" loading="lazy">
          <div>
            <div class="recent-chip-title">${escapeHtml(s.model)}</div>
            <div class="recent-chip-sub tnum">${escapeHtml(s.spotterName || "Alex")} &bull; ${escapeHtml(s.distance || "Nearby")}</div>
          </div>
        </button>
      `;
    }).join("");

    const selected = sightings.find((s) => s.id === state.selectedSightingId);
    const card = $("sightingPreviewCard");
    if (selected) {
      $("previewImg").src = selected.photo;
      $("previewTitle").textContent = `${selected.year} ${selected.make} ${selected.model}`;
      $("previewMeta").textContent = `${TIERS[selected.tier].label} • ${selected.spotterName || "Alex Rivera"}`;
      $("previewDistance").textContent = `${selected.distance || "0.8 mi away"}${state.approxLocation ? " • approx" : ""}`;
      card.hidden = false;
    } else {
      card.hidden = true;
    }
  }

  // ==================== SPOT CAMERA DEMO ====================
  function syncSpotPreview() {
    const car = SAMPLE_CAPTURE_POOL[state.sampleIndex % SAMPLE_CAPTURE_POOL.length];
    $("spotPreviewImg").src = car.photo;
    $("spotPreviewImg").alt = `Sample viewfinder preview: ${car.year} ${car.make} ${car.model}`;
  }

  function triggerDemoCapture() {
    if (state.isAnalyzing) return;
    if (state.wallet.remainingSnaps <= 0) {
      openPassShop();
      return;
    }
    const now = Date.now();
    const waitMs = 6000 - (now - state.lastCaptureMs);
    if (state.lastCaptureMs > 0 && waitMs > 0) {
      showToast(`Cooldown active — wait ${Math.ceil(waitMs / 1000)}s between scans`);
      return;
    }

    state.isAnalyzing = true;
    state.lastCaptureMs = now;
    $("shutterBtn").disabled = true;
    $("spotViewport").classList.add("analyzing");
    $("spotAnalyzingOverlay").hidden = false;

    const steps = [
      "Checking framing & anti-cheat blur score...",
      "Running simulated AI vehicle check...",
      "Estimating rarity score & market specs..."
    ];
    let stepIdx = 0;
    $("spotAnalyzingText").textContent = steps[0];
    const interval = setInterval(() => {
      stepIdx += 1;
      if (stepIdx < steps.length) $("spotAnalyzingText").textContent = steps[stepIdx];
    }, 520);

    setTimeout(() => {
      clearInterval(interval);
      const template = SAMPLE_CAPTURE_POOL[state.sampleIndex % SAMPLE_CAPTURE_POOL.length];
      const coinsEarned = TIERS[template.tier].coins;
      const newCar = {
        ...template,
        id: `${template.id}-${Date.now()}`,
        spottedAt: Date.now(),
        mapX: 30 + Math.floor(Math.random() * 44),
        mapY: 32 + Math.floor(Math.random() * 38),
        distance: "0.2 mi away",
        isOwn: true,
        spotterName: "Alex Rivera"
      };

      state.garage.unshift(newCar);
      state.wallet.remainingSnaps = Math.max(0, state.wallet.remainingSnaps - 1);
      state.wallet.coins += coinsEarned;
      state.sampleIndex = (state.sampleIndex + 1) % SAMPLE_CAPTURE_POOL.length;
      state.isAnalyzing = false;

      $("shutterBtn").disabled = false;
      $("spotViewport").classList.remove("analyzing");
      $("spotAnalyzingOverlay").hidden = true;

      syncSpotPreview();
      syncChrome();
      renderGarage();
      showTrophyDialog(newCar, coinsEarned);
    }, 1650);
  }

  function showTrophyDialog(car, coinsAwarded) {
    const t = TIERS[car.tier];
    $("trophyDialogBody").innerHTML = `
      <div class="trophy-banner" style="background:${t.bg}; border-color:${t.border};">
        <div>
          <div style="font-size:9px; font-weight:600; letter-spacing:0.06em; color:var(--ink-muted);">RARITY &bull; TROPHY UNLOCKED</div>
          <div style="font-size:15px; font-weight:700; color:${t.color};">${t.label.toUpperCase()}</div>
        </div>
        <div style="text-align:right;">
          <div style="display:flex; gap:5px; justify-content:flex-end;">
            <span class="tier-badge tnum" style="background:var(--card); color:${t.color}; border:1px solid ${t.border};">${car.rarityScore}/100</span>
            <span class="pts-pill tnum">+${car.points} PTS</span>
          </div>
          <div class="tnum" style="margin-top:4px; display:inline-block; padding:2px 7px; border-radius:var(--radius-md); background:var(--accent-soft); border:1px solid var(--accent-border); color:var(--accent); font-size:10px; font-weight:700;">+${coinsAwarded} COINS</div>
        </div>
      </div>

      <img class="detail-hero-photo" src="${escapeHtml(car.photo)}" alt="${escapeHtml(car.model)}">
      <div style="text-align:center; margin-top:10px;">
        <div class="kicker">AI Vehicle Check &bull; Demo Scan</div>
        <h2 class="sheet-title" style="margin-top:2px;">${car.year} ${escapeHtml(car.make)} ${escapeHtml(car.model)}</h2>
        <p class="car-trim">${escapeHtml(car.trim)}</p>
      </div>

      <div class="telemetry-grid">
        <div class="telemetry-cell"><div class="telemetry-label">Est. HP</div><div class="telemetry-value tnum">${car.hp} HP</div></div>
        <div class="telemetry-cell"><div class="telemetry-label">0&ndash;60 MPH</div><div class="telemetry-value tnum">${escapeHtml(car.zeroToSixty)}</div></div>
        <div class="telemetry-cell"><div class="telemetry-label">Top Speed</div><div class="telemetry-value tnum">${car.topSpeed} MPH</div></div>
        <div class="telemetry-cell"><div class="telemetry-label">Est. Value</div><div class="telemetry-value tnum">${fmtMoney(car.price)}</div></div>
      </div>
      <div class="ai-note">Simulated browser scan &bull; Real Android app uses CameraX + Firebase AI Logic</div>

      <div style="display:flex; gap:8px; margin-top:12px;">
        <button class="btn-outline-pill" type="button" data-close-modal="trophyModal" style="flex:1;">Keep Spotting</button>
        <button class="btn-primary-pill" type="button" id="trophyViewGarageBtn" style="flex:1;">View in Garage</button>
      </div>
    `;
    $("trophyViewGarageBtn").addEventListener("click", () => {
      closeModal("trophyModal");
      switchTab("garage");
    });
    openModal("trophyModal");
  }

  // ==================== PASS SHOP SHEET (FREE ONLY) ====================
  function renderBoosterPacks() {
    $("boosterPacksList").innerHTML = BOOSTER_PACKS.map((p) => {
      const canAfford = state.wallet.coins >= p.coins;
      return `
        <div class="booster-card">
          <div>
            <div style="font-size:14px; font-weight:700; color:var(--ink-primary);">
              ${escapeHtml(p.title)}
              ${p.badge ? `<span class="booster-badge">${escapeHtml(p.badge)}</span>` : ""}
            </div>
            <div style="font-size:11.5px; color:var(--ink-muted); margin-top:2px;">${escapeHtml(p.subtitle)}</div>
          </div>
          <button class="btn-primary-pill tnum" type="button" data-buy-pack="${p.id}" ${canAfford ? "" : "disabled"} style="min-height:38px; white-space:nowrap;">
            ${p.coins} Coins
          </button>
        </div>
      `;
    }).join("");

    const msgBox = $("shopMessageBox");
    if (state.shopMessage) {
      msgBox.textContent = state.shopMessage;
      msgBox.hidden = false;
    } else {
      msgBox.hidden = true;
    }
  }

  function openPassShop() {
    state.shopMessage = null;
    syncChrome();
    renderBoosterPacks();
    openModal("passShopModal");
  }

  function redeemPack(packId) {
    const pack = BOOSTER_PACKS.find((p) => p.id === packId);
    if (!pack) return;
    if (state.wallet.coins < pack.coins) {
      state.shopMessage = `Not enough Spot Coins yet. Spot cars to earn free coins.`;
      renderBoosterPacks();
      return;
    }
    state.wallet.coins -= pack.coins;
    state.wallet.remainingSnaps += pack.snaps;
    state.wallet.totalLimit += pack.snaps;
    state.shopMessage = `Unlocked ${pack.title}! You now have ${state.wallet.remainingSnaps} snaps remaining today.`;
    syncChrome();
    renderBoosterPacks();
    showToast(`${pack.title} unlocked with earned coins`);
  }

  // ==================== FRIENDS SCREEN ====================
  function renderFriends() {
    const friends = state.spotters.filter((s) => s.status === "FRIENDS");
    const incoming = state.spotters.filter((s) => s.status === "REQUEST_RECEIVED");
    const outgoing = state.spotters.filter((s) => s.status === "REQUEST_SENT");

    $("friendsCountText").textContent = String(friends.length);
    $("friendsTabRoster").classList.toggle("active", state.friendsSection === "friends");
    $("friendsTabRoster").setAttribute("aria-selected", String(state.friendsSection === "friends"));
    $("friendsTabRequests").classList.toggle("active", state.friendsSection === "requests");
    $("friendsTabRequests").setAttribute("aria-selected", String(state.friendsSection === "requests"));

    const container = $("friendsContent");
    if (state.friendsSection === "requests") {
      let html = `<div class="section-label tnum">Incoming Requests (${incoming.length})</div>`;
      if (incoming.length === 0) {
        html += `
          <div class="empty-card">
            <div class="empty-icon">${ICONS.users}</div>
            <h3>No pending incoming requests</h3>
            <p>Accept or decline incoming spotter friend requests here.</p>
            <button class="btn-primary-pill" type="button" id="goFindSpottersBtn">Find Spotters</button>
          </div>
        `;
      } else {
        html += incoming.map((r) => `
          <div class="social-card">
            <div class="social-row">
              <div class="avatar-circle">${escapeHtml(r.name[0])}</div>
              <div class="person-meta">
                <div class="person-name">${escapeHtml(r.name)}</div>
                <div class="person-sub">${escapeHtml(r.handle)} &bull; ${escapeHtml(r.rankTitle)}</div>
                <div class="person-highlight tnum">Top: ${escapeHtml(r.topCar)} &bull; ${r.score.toLocaleString()} pts</div>
              </div>
            </div>
            <div class="req-actions">
              <button class="btn-primary-pill" type="button" data-accept-id="${r.id}">Accept</button>
              <button class="btn-outline-pill" type="button" data-decline-id="${r.id}">Decline</button>
            </div>
          </div>
        `).join("");
      }

      if (outgoing.length > 0) {
        html += `<div class="section-label tnum" style="margin-top:4px;">Sent Requests (${outgoing.length})</div>`;
        html += outgoing.map((r) => `
          <div class="social-card">
            <div class="social-row">
              <div class="avatar-circle">${escapeHtml(r.name[0])}</div>
              <div class="person-meta">
                <div class="person-name">${escapeHtml(r.name)}</div>
                <div class="person-sub">${escapeHtml(r.handle)} &bull; Waiting for reply</div>
              </div>
              <button class="btn-outline-pill" type="button" data-cancel-id="${r.id}" style="min-height:36px; padding:0 10px; font-size:11px;">Cancel</button>
            </div>
          </div>
        `).join("");
      }

      container.innerHTML = html;
      const go = $("goFindSpottersBtn");
      if (go) go.addEventListener("click", () => {
        state.communitySection = "search";
        switchTab("community");
      });
      return;
    }

    let html = `
      <div class="battle-banner">
        <div style="flex:1; min-width:0;">
          <div class="battle-kicker">
            ${ICONS.zap}
            Garage Battles
          </div>
          <p class="battle-desc">${friends.length ? "Challenge a friend to compare your top horsepower and speed." : "Add friends in Community to battle garages head-to-head."}</p>
        </div>
        <button class="btn-primary-pill" type="button" id="quickBattleBtn" style="flex-shrink:0;">
          ${friends.length ? "Quick Battle" : "Find Friends"}
        </button>
      </div>
    `;

    if (friends.length === 0) {
      html += `
        <div class="empty-card">
          <div class="empty-icon">${ICONS.users}</div>
          <h3>No friends connected yet</h3>
          <p>Accept requests or search for spotters in Community to compare garages.</p>
          <button class="btn-primary-pill" type="button" id="emptyFindFriendsBtn">Find Spotters</button>
        </div>
      `;
    } else {
      html += `<div class="section-label tnum">Your Friends (${friends.length})</div>`;
      html += friends.map((f) => `
        <div class="social-card">
          <div class="social-row">
            <div class="avatar-circle">${escapeHtml(f.name[0])}</div>
            <div class="person-meta">
              <div class="person-name">${escapeHtml(f.name)}</div>
              <div class="person-sub tnum">${escapeHtml(f.handle)} &bull; ${f.cars} cars</div>
              <div class="person-highlight">Top: ${escapeHtml(f.topCar)}</div>
            </div>
            <button class="btn-outline-pill" type="button" data-battle-id="${f.id}" style="min-height:36px; padding:0 10px; font-size:11px;">Battle</button>
          </div>
        </div>
      `).join("");

      html += `<div class="section-label" style="margin-top:4px;">Recent Activity</div>`;
      html += friends.map((f) => `
        <article class="activity-card">
          <div class="activity-head">
            <div style="display:flex; align-items:center; gap:8px; min-width:0;">
              <div class="avatar-circle" style="width:34px; height:34px; font-size:12px;">${escapeHtml(f.name[0])}</div>
              <div class="person-meta">
                <div class="person-name" style="font-size:13px;">${escapeHtml(f.name)}</div>
                <div class="person-sub">Spotted recently &bull; ${escapeHtml(f.handle)}</div>
              </div>
            </div>
            <span class="pts-pill tnum">+${f.hp} HP</span>
          </div>
          <img class="activity-photo" src="${escapeHtml(f.photo)}" alt="${escapeHtml(f.topCar)}" loading="lazy">
          <div class="activity-foot">
            <div style="font-size:14px; font-weight:700; letter-spacing:-0.02em;">${escapeHtml(f.topCar)}</div>
            <span class="tier-badge tnum" style="background:var(--accent-soft); color:var(--accent); border:1px solid var(--accent-border);">${f.speed} MPH</span>
          </div>
        </article>
      `).join("");
    }

    container.innerHTML = html;
    const emptyFindBtn = $("emptyFindFriendsBtn");
    if (emptyFindBtn) emptyFindBtn.addEventListener("click", () => {
      state.communitySection = "search";
      switchTab("community");
    });
    $("quickBattleBtn").addEventListener("click", () => {
      if (friends.length) openBattleModal(friends[0]);
      else {
        state.communitySection = "search";
        switchTab("community");
      }
    });
  }

  function openBattleModal(friend) {
    const me = getUserStats();
    const myHp = me.topHp;
    const myWin = myHp >= friend.hp;
    $("battleDialogBody").innerHTML = `
      <div class="sheet-header">
        <div>
          <div class="kicker">Head-to-Head</div>
          <h2 class="sheet-title">Garage Battle</h2>
        </div>
        <button class="circle-btn" type="button" data-close-modal="battleModal" aria-label="Close battle" style="width:40px; height:40px;">${ICONS.close}</button>
      </div>
      <div class="battle-vs-grid">
        <div class="battle-side ${myWin ? "winner" : ""}">
          <div style="font-weight:700;">You</div>
          <div style="font-size:11px; color:var(--ink-secondary); margin-top:2px;">${escapeHtml(me.rarest ? me.rarest.model : "No Car")}</div>
          <div class="tnum" style="font-size:19px; font-weight:700; color:var(--accent); margin-top:6px;">${myHp} HP</div>
          <div class="tnum" style="font-size:11px; color:var(--ink-muted);">${me.topSpeed} MPH</div>
        </div>
        <div class="battle-vs-badge">VS</div>
        <div class="battle-side ${!myWin ? "winner" : ""}">
          <div style="font-weight:700;">${escapeHtml(friend.name.split(" ")[0])}</div>
          <div style="font-size:11px; color:var(--ink-secondary); margin-top:2px;">${escapeHtml(friend.topCar)}</div>
          <div class="tnum" style="font-size:19px; font-weight:700; color:var(--ink-primary); margin-top:6px;">${friend.hp} HP</div>
          <div class="tnum" style="font-size:11px; color:var(--ink-muted);">${friend.speed} MPH</div>
        </div>
      </div>
      <p style="text-align:center; font-size:12px; color:var(--ink-secondary); margin:12px 0;">
        ${myWin ? "Your top vehicle wins on horsepower!" : `${escapeHtml(friend.name)} takes this round on horsepower. Spot a hypercar in the Spot tab!`}
      </p>
      <button class="btn-primary-pill" type="button" data-close-modal="battleModal" style="width:100%;">Done</button>
    `;
    openModal("battleModal");
  }

  // ==================== COMMUNITY SCREEN ====================
  function renderCommunitySkeleton() {
    const container = $("communityContent");
    container.innerHTML = [1, 2, 3].map(() => `
      <div class="skeleton-row-card" aria-hidden="true">
        <div class="skeleton-block skeleton-avatar"></div>
        <div class="skeleton-stack">
          <div class="skeleton-block skeleton-line-lg"></div>
          <div class="skeleton-block skeleton-line-sm"></div>
        </div>
        <div class="skeleton-block skeleton-metric"></div>
      </div>
    `).join("");
  }

  function renderCommunity() {
    const lb = buildLeaderboard();
    $("standingsCountText").textContent = String(lb.length);
    const isSearch = state.communitySection === "search";
    $("communityTabStandings").classList.toggle("active", !isSearch);
    $("communityTabSearch").classList.toggle("active", isSearch);
    $("communitySearchToggle").classList.toggle("active", isSearch);
    $("profileStatusCard").hidden = isSearch;

    const container = $("communityContent");
    if (isSearch) {
      const q = state.playerSearch.trim().toLowerCase();
      const results = state.spotters.filter((s) =>
        !q || `${s.name} ${s.handle} ${s.rankTitle} ${s.topCar}`.toLowerCase().includes(q)
      );
      container.innerHTML = `
        <div class="social-card" style="background:var(--surface);">
          <div class="kicker" style="margin-bottom:6px;">Find Spotters</div>
          <label class="search-box" for="playerSearchInput">
            ${ICONS.search}
            <input id="playerSearchInput" type="search" value="${escapeHtml(state.playerSearch)}" placeholder="Search by name, @handle, rank, or car...">
          </label>
        </div>
        ${results.length === 0 ? `
          <div class="empty-card">
            <div class="empty-icon">${ICONS.search}</div>
            <h3>No matching spotters found</h3>
            <p>Try a different name, @handle, or vehicle model.</p>
            <button class="btn-primary-pill" type="button" id="clearSpotterSearchBtn">Clear Search</button>
          </div>
        ` : results.map((p) => {
          let btnHtml = `<button class="btn-primary-pill" type="button" data-req-id="${p.id}" style="min-height:36px; padding:0 10px; font-size:11px;">Request</button>`;
          if (p.status === "FRIENDS") btnHtml = `<button class="btn-outline-pill" type="button" data-inspect-spotter="${p.id}" style="min-height:36px; padding:0 10px; font-size:11px; color:var(--accent); background:var(--accent-soft); border-color:var(--accent-border);">Friends</button>`;
          else if (p.status === "REQUEST_SENT") btnHtml = `<button class="btn-outline-pill" type="button" data-cancel-id="${p.id}" style="min-height:36px; padding:0 10px; font-size:11px;">Requested</button>`;
          else if (p.status === "REQUEST_RECEIVED") btnHtml = `<button class="btn-primary-pill" type="button" data-accept-id="${p.id}" style="min-height:36px; padding:0 10px; font-size:11px;">Accept</button>`;
          return `
            <div class="social-card">
              <div class="social-row">
                <div class="avatar-circle">${escapeHtml(p.name[0])}</div>
                <div class="person-meta">
                  <div class="person-name">${escapeHtml(p.name)}</div>
                  <div class="person-sub">${escapeHtml(p.handle)} &bull; ${escapeHtml(p.rankTitle)}</div>
                  <div class="person-highlight tnum">Top: ${escapeHtml(p.topCar)} &bull; ${p.score.toLocaleString()} pts</div>
                </div>
                ${btnHtml}
              </div>
            </div>
          `;
        }).join("")}
      `;
      $("playerSearchInput").addEventListener("input", (e) => {
        state.playerSearch = e.target.value;
        const pos = e.target.selectionStart;
        renderCommunity();
        const next = $("playerSearchInput");
        next.focus();
        next.setSelectionRange(pos, pos);
      });
      const clearBtn = $("clearSpotterSearchBtn");
      if (clearBtn) {
        clearBtn.addEventListener("click", () => {
          state.playerSearch = "";
          renderCommunity();
        });
      }
      return;
    }

    const cats = [
      { id: "POINTS", label: "Points" },
      { id: "CARS", label: "Cars Snapped" },
      { id: "UNIQUE", label: "Unique Models" },
      { id: "HP", label: "Max HP" }
    ];
    const times = [
      { id: "ALL_TIME", label: "All Time" },
      { id: "MONTH", label: "This Month" },
      { id: "WEEK", label: "This Week" }
    ];

    const first = lb[0];
    const second = lb[1];
    const third = lb[2];
    const catLabel = cats.find((c) => c.id === state.lbCategory).label.toUpperCase();
    const timeLabel = times.find((t) => t.id === state.lbTimeframe).label.toUpperCase();

    container.innerHTML = `
      <div class="filters-stack">
        <div class="h-scroll">
          ${cats.map((c) => `<button class="chip ${state.lbCategory === c.id ? "active-dark" : ""}" type="button" data-lbcat="${c.id}">${c.label}</button>`).join("")}
        </div>
        <div class="h-scroll">
          ${times.map((t) => `<button class="chip tier-chip ${state.lbTimeframe === t.id ? "active-accent" : ""}" type="button" data-lbtime="${t.id}">${t.label}</button>`).join("")}
        </div>
      </div>

      ${lb.length >= 3 ? `
        <div class="podium-card">
          <button class="podium-col" type="button" data-inspect-spotter="${second.isMe ? "" : second.id}">
            <div class="podium-avatar">${escapeHtml(second.name[0])}</div>
            <div class="podium-name">${escapeHtml(second.name.split(" ")[0])}</div>
            <div class="podium-metric" style="color:var(--ink-secondary);">${escapeHtml(lbMetric(second))}</div>
            <div class="podium-pillar r2">2</div>
          </button>
          <button class="podium-col" type="button" data-inspect-spotter="${first.isMe ? "" : first.id}">
            <div class="podium-avatar" style="border-color:var(--accent); color:var(--accent); background:var(--accent-soft);">${escapeHtml(first.name[0])}</div>
            <div class="podium-name">${escapeHtml(first.name.split(" ")[0])}</div>
            <div class="podium-metric" style="color:var(--accent);">${escapeHtml(lbMetric(first))}</div>
            <div class="podium-pillar r1">1</div>
          </button>
          <button class="podium-col" type="button" data-inspect-spotter="${third.isMe ? "" : third.id}">
            <div class="podium-avatar">${escapeHtml(third.name[0])}</div>
            <div class="podium-name">${escapeHtml(third.name.split(" ")[0])}</div>
            <div class="podium-metric" style="color:var(--ink-muted);">${escapeHtml(lbMetric(third))}</div>
            <div class="podium-pillar r3">3</div>
          </button>
        </div>
      ` : ""}

      <div class="section-label tnum" style="margin-top:2px;">${catLabel} &bull; ${timeLabel} (${lb.length})</div>
      ${lb.map((e) => `
        <button class="leaderboard-row ${e.isMe ? "you" : ""}" type="button" data-inspect-spotter="${e.isMe ? "" : e.id}">
          <span class="lb-rank">${e.rank}</span>
          <div class="avatar-circle" style="width:36px; height:36px; font-size:13px;">${escapeHtml(e.name[0])}</div>
          <div class="person-meta">
            <div class="person-name">${escapeHtml(e.name)} ${e.isMe ? "(You)" : ""}</div>
            <div class="person-sub">${escapeHtml(lbSubtitle(e))}</div>
          </div>
          <span class="lb-metric">${escapeHtml(lbMetric(e))}</span>
        </button>
      `).join("")}
    `;
  }

  function openSpotterDetail(spotterId) {
    const s = state.spotters.find((x) => x.id === spotterId);
    if (!s) return;
    $("spotterDetailBody").innerHTML = `
      <div class="sheet-header">
        <div style="display:flex; align-items:center; gap:10px;">
          <div class="avatar-circle lg">${escapeHtml(s.name[0])}</div>
          <div>
            <h2 class="sheet-title">${escapeHtml(s.name)}</h2>
            <p class="car-trim">${escapeHtml(s.handle)} &bull; ${escapeHtml(s.rankTitle)}</p>
          </div>
        </div>
        <button class="circle-btn" type="button" data-close-modal="spotterDetailModal" aria-label="Close profile" style="width:40px; height:40px;">${ICONS.close}</button>
      </div>
      <img class="detail-hero-photo" src="${escapeHtml(s.photo)}" alt="${escapeHtml(s.topCar)}">
      <div class="telemetry-grid">
        <div class="telemetry-cell"><div class="telemetry-label">Total Score</div><div class="telemetry-value tnum">${s.score.toLocaleString()} pts</div></div>
        <div class="telemetry-cell"><div class="telemetry-label">Cars Spotted</div><div class="telemetry-value tnum">${s.cars}</div></div>
        <div class="telemetry-cell"><div class="telemetry-label">Top Vehicle</div><div class="telemetry-value" style="font-size:12.5px;">${escapeHtml(s.topCar)}</div></div>
        <div class="telemetry-cell"><div class="telemetry-label">Peak HP</div><div class="telemetry-value tnum">${s.hp} HP</div></div>
      </div>
    `;
    openModal("spotterDetailModal");
  }

  // ==================== EVENT BINDINGS ====================
  function bindEvents() {
    document.querySelectorAll("[data-nav]").forEach((el) => {
      el.addEventListener("click", (e) => {
        e.preventDefault();
        switchTab(el.dataset.nav);
      });
    });

    $("topWalletBtn").addEventListener("click", openPassShop);
    $("spotQuotaBtn").addEventListener("click", openPassShop);
    $("dockOpenShopBtn").addEventListener("click", openPassShop);
    $("profileOpenShopBtn").addEventListener("click", openPassShop);
    $("quickRefillSnapBtn").addEventListener("click", () => {
      if (state.wallet.coins >= 50) {
        state.wallet.coins -= 50;
        state.wallet.remainingSnaps += 1;
        state.wallet.totalLimit += 1;
        syncChrome();
        showToast("+1 Snap unlocked for 50 Coins");
      }
    });

    $("demoBannerClose").addEventListener("click", () => { $("demoBanner").hidden = true; });

    document.addEventListener("click", (e) => {
      const closeTarget = e.target.closest("[data-close-modal]");
      if (closeTarget) {
        closeModal(closeTarget.dataset.closeModal);
        return;
      }
      if (e.target.classList.contains("modal-backdrop")) {
        e.target.hidden = true;
      }

      const buyBtn = e.target.closest("[data-buy-pack]");
      if (buyBtn) redeemPack(buyBtn.dataset.buyPack);

      const acc = e.target.closest("[data-accept-id]");
      if (acc) {
        const p = state.spotters.find((x) => x.id === acc.dataset.acceptId);
        if (p) { p.status = "FRIENDS"; syncChrome(); renderFriends(); renderCommunity(); showToast(`Now friends with ${p.name}`); }
      }
      const dec = e.target.closest("[data-decline-id]");
      if (dec) {
        const p = state.spotters.find((x) => x.id === dec.dataset.declineId);
        if (p) { p.status = "NONE"; syncChrome(); renderFriends(); renderCommunity(); showToast(`Declined request from ${p.name}`); }
      }
      const req = e.target.closest("[data-req-id]");
      if (req) {
        const p = state.spotters.find((x) => x.id === req.dataset.reqId);
        if (p) { p.status = "REQUEST_SENT"; syncChrome(); renderFriends(); renderCommunity(); showToast(`Friend request sent to ${p.name}`); }
      }
      const can = e.target.closest("[data-cancel-id]");
      if (can) {
        const p = state.spotters.find((x) => x.id === can.dataset.cancelId);
        if (p) { p.status = "NONE"; syncChrome(); renderFriends(); renderCommunity(); showToast(`Cancelled request to ${p.name}`); }
      }
      const bat = e.target.closest("[data-battle-id]");
      if (bat) {
        const p = state.spotters.find((x) => x.id === bat.dataset.battleId);
        if (p) openBattleModal(p);
      }
      const insp = e.target.closest("[data-inspect-spotter]");
      if (insp && insp.dataset.inspectSpotter) {
        openSpotterDetail(insp.dataset.inspectSpotter);
      }
    });

    $("garageSearchInput").addEventListener("input", (e) => {
      state.searchQuery = e.target.value;
      $("garageSearchClear").hidden = !state.searchQuery;
      renderGarage();
    });
    $("garageSearchClear").addEventListener("click", () => {
      state.searchQuery = "";
      $("garageSearchInput").value = "";
      $("garageSearchClear").hidden = true;
      renderGarage();
    });
    $("garageSortBtn").addEventListener("click", (e) => {
      e.stopPropagation();
      const menu = $("garageSortMenu");
      menu.hidden = !menu.hidden;
      $("garageSortBtn").setAttribute("aria-expanded", String(!menu.hidden));
    });
    $("garageSortMenu").addEventListener("click", (e) => {
      const opt = e.target.closest("[data-sort]");
      if (!opt) return;
      state.sortOrder = opt.dataset.sort;
      document.querySelectorAll(".sort-option").forEach((b) => b.classList.toggle("active", b === opt));
      $("garageSortMenu").hidden = true;
      renderGarage();
    });
    document.addEventListener("click", () => {
      if (!$("garageSortMenu").hidden) $("garageSortMenu").hidden = true;
    });
    $("garageBrandChips").addEventListener("click", (e) => {
      const b = e.target.closest("[data-brand]");
      if (b) { state.brandFilter = b.dataset.brand; renderGarage(); }
    });
    $("garageTierChips").addEventListener("click", (e) => {
      const b = e.target.closest("[data-tier]");
      if (b) { state.tierFilter = b.dataset.tier || null; renderGarage(); }
    });
    $("garageCarList").addEventListener("click", (e) => {
      const share = e.target.closest("[data-share-id]");
      if (share) {
        e.stopPropagation();
        const car = state.garage.find((c) => c.id === share.dataset.shareId);
        if (car) showToast(`Shared ${car.year} ${car.make} ${car.model} (demo)`);
        return;
      }
      const card = e.target.closest("[data-car-id]");
      if (card) {
        const car = state.garage.find((c) => c.id === card.dataset.carId);
        if (car) openCarDetail(car, true);
      }
    });

    // Radar controls
    $("radarModeToggle").addEventListener("click", () => {
      state.radarMode = state.radarMode === "map" ? "radar" : "map";
      renderRadar();
    });
    $("mapZoomIn").addEventListener("click", () => {
      state.radarZoom = Math.min(1.75, +(state.radarZoom + 0.25).toFixed(2));
      renderRadar();
    });
    $("mapZoomOut").addEventListener("click", () => {
      state.radarZoom = Math.max(0.85, +(state.radarZoom - 0.25).toFixed(2));
      renderRadar();
    });
    $("mapCenterBtn").addEventListener("click", () => {
      state.radarZoom = 1;
      state.selectedSightingId = null;
      renderRadar();
      showToast("Centered on your demo location");
    });
    $("mapLayerBtn").addEventListener("click", () => {
      state.mapLayer = state.mapLayer === "streets" ? "satellite" : "streets";
      renderRadar();
    });
    $("radarScopeChips").addEventListener("click", (e) => {
      const b = e.target.closest("[data-scope]");
      if (b) { state.radarScope = b.dataset.scope; renderRadar(); }
    });
    $("radarTierChips").addEventListener("click", (e) => {
      const b = e.target.closest("[data-rtier]");
      if (b) { state.radarTier = b.dataset.rtier || null; renderRadar(); }
    });
    $("radarEmptyResetBtn").addEventListener("click", () => {
      state.radarScope = "ALL";
      state.radarTier = null;
      renderRadar();
    });
    $("radarPinsContainer").addEventListener("click", (e) => {
      const p = e.target.closest("[data-pin-id]");
      if (p) { state.selectedSightingId = p.dataset.pinId; renderRadar(); }
    });
    $("radarRecentStrip").addEventListener("click", (e) => {
      const c = e.target.closest("[data-chip-id]");
      if (c) { state.selectedSightingId = c.dataset.chipId; renderRadar(); }
    });
    $("previewCloseBtn").addEventListener("click", () => { state.selectedSightingId = null; renderRadar(); });
    $("previewInspectBtn").addEventListener("click", () => {
      const s = getFilteredSightings().find((x) => x.id === state.selectedSightingId);
      if (s) openCarDetail(s, s.isOwn);
    });

    // Spot camera controls
    $("spotTorchBtn").addEventListener("click", () => {
      state.torchOn = !state.torchOn;
      $("spotTorchBtn").classList.toggle("active", state.torchOn);
      $("spotViewport").classList.toggle("torch-on", state.torchOn);
    });
    $("spotFlipBtn").addEventListener("click", () => {
      state.frontCam = !state.frontCam;
      $("spotViewport").classList.toggle("front-cam", state.frontCam);
    });
    $("samplePrevBtn").addEventListener("click", () => {
      state.sampleIndex = (state.sampleIndex - 1 + SAMPLE_CAPTURE_POOL.length) % SAMPLE_CAPTURE_POOL.length;
      syncSpotPreview();
    });
    $("sampleNextBtn").addEventListener("click", () => {
      state.sampleIndex = (state.sampleIndex + 1) % SAMPLE_CAPTURE_POOL.length;
      syncSpotPreview();
    });
    $("shutterBtn").addEventListener("click", triggerDemoCapture);

    // Friends tabs
    $("friendsTabRoster").addEventListener("click", () => { state.friendsSection = "friends"; renderFriends(); });
    $("friendsTabRequests").addEventListener("click", () => { state.friendsSection = "requests"; renderFriends(); });

    // Community controls
    $("communityTabStandings").addEventListener("click", () => { state.communitySection = "standings"; renderCommunity(); });
    $("communityTabSearch").addEventListener("click", () => { state.communitySection = "search"; renderCommunity(); });
    $("communitySearchToggle").addEventListener("click", () => {
      state.communitySection = state.communitySection === "search" ? "standings" : "search";
      renderCommunity();
    });
    $("communityRefreshBtn").addEventListener("click", () => {
      state.communitySection = "standings";
      renderCommunitySkeleton();
      setTimeout(() => {
        renderCommunity();
        showToast("Leaderboard standings refreshed");
      }, 360);
    });
    $("communityContent").addEventListener("click", (e) => {
      const cat = e.target.closest("[data-lbcat]");
      if (cat) { state.lbCategory = cat.dataset.lbcat; renderCommunity(); return; }
      const time = e.target.closest("[data-lbtime]");
      if (time) { state.lbTimeframe = time.dataset.lbtime; renderCommunity(); }
    });
    $("approxLocationToggle").addEventListener("change", (e) => {
      state.approxLocation = e.target.checked;
      renderRadar();
      showToast(state.approxLocation ? "Approximate location ON (~1.1 km)" : "Exact public location ON (demo)");
    });
    $("signOutBtn").addEventListener("click", () => showToast("Sign Out uses Google Credential Manager on Android"));
    $("deleteAccountBtn").addEventListener("click", () => openModal("deleteConfirmModal"));
    $("confirmDeleteBtn").addEventListener("click", () => {
      state.garage = structuredClone(INITIAL_GARAGE);
      state.spotters = structuredClone(INITIAL_SPOTTERS);
      state.wallet = { coins: 150, remainingSnaps: 5, totalLimit: 5, baseLimit: 5 };
      state.selectedSightingId = null;
      state.approxLocation = true;
      $("approxLocationToggle").checked = true;
      closeModal("deleteConfirmModal");
      syncChrome();
      renderGarage();
      renderRadar();
      renderFriends();
      renderCommunity();
      showToast("Demo account data cleared & reset");
    });

    document.addEventListener("keydown", (e) => {
      if (e.key === "Escape") {
        document.querySelectorAll(".modal-backdrop").forEach((m) => { m.hidden = true; });
      }
    });

    window.addEventListener("hashchange", () => {
      const h = location.hash.replace("#", "");
      if (h) switchTab(h, false);
    });
  }

  // ==================== INIT ====================
  bindEvents();
  syncSpotPreview();
  syncChrome();
  renderGarage();
  const initialHash = location.hash.replace("#", "");
  switchTab(initialHash || "garage", false);
})();
