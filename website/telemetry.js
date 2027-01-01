(() => {
  'use strict';

  const canvas = document.getElementById('telemetryBgCanvas');
  if (!canvas) return;
  const ctx = canvas.getContext('2d');
  if (!ctx) return;

  const reducedMotionQuery = window.matchMedia('(prefers-reduced-motion: reduce)');
  const coarsePointerQuery = window.matchMedia('(pointer: coarse)');

  let width = 0;
  let height = 0;
  let dpr = 1;
  let rafId = null;

  const pointer = {
    x: 0.5,
    y: 0.5,
    targetX: 0.5,
    targetY: 0.5,
    clientX: -999,
    clientY: -999,
    smoothClientX: -999,
    smoothClientY: -999,
    active: false
  };

  // Minimalist drifting automotive telemetry primitives (reticles, horizon lines, corner brackets)
  const nodes = [
    { kind: 'reticle', x: 0.14, y: 0.22, r: 42, vx: 0.000018, vy: -0.000012, depth: 22, angle: 0.2, va: 0.00045 },
    { kind: 'reticle', x: 0.86, y: 0.26, r: 58, vx: -0.000015, vy: 0.000014, depth: 30, angle: 1.1, va: -0.00035 },
    { kind: 'reticle', x: 0.78, y: 0.78, r: 34, vx: -0.000012, vy: -0.000016, depth: 18, angle: 0.7, va: 0.0005 },
    { kind: 'bracket', x: 0.18, y: 0.74, r: 28, vx: 0.000014, vy: 0.000010, depth: 24, angle: 0, va: 0 },
    { kind: 'bracket', x: 0.54, y: 0.15, r: 22, vx: -0.000010, vy: 0.000015, depth: 16, angle: 0, va: 0 },
    { kind: 'vector', x: 0.28, y: 0.48, r: 96, vx: 0.000022, vy: 0.000006, depth: 26, angle: -0.18, va: 0 },
    { kind: 'vector', x: 0.70, y: 0.54, r: 112, vx: -0.000020, vy: -0.000008, depth: 28, angle: 0.14, va: 0 }
  ];

  function resize() {
    dpr = Math.min(window.devicePixelRatio || 1, 2);
    width = window.innerWidth;
    height = window.innerHeight;
    canvas.width = Math.round(width * dpr);
    canvas.height = Math.round(height * dpr);
    canvas.style.width = `${width}px`;
    canvas.style.height = `${height}px`;
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
  }

  function drawBracketBox(cx, cy, halfSize, leg, stroke) {
    ctx.strokeStyle = stroke;
    ctx.lineWidth = 1;
    ctx.beginPath();
    // Top-left
    ctx.moveTo(cx - halfSize, cy - halfSize + leg);
    ctx.lineTo(cx - halfSize, cy - halfSize);
    ctx.lineTo(cx - halfSize + leg, cy - halfSize);
    // Top-right
    ctx.moveTo(cx + halfSize - leg, cy - halfSize);
    ctx.lineTo(cx + halfSize, cy - halfSize);
    ctx.lineTo(cx + halfSize, cy - halfSize + leg);
    // Bottom-left
    ctx.moveTo(cx - halfSize, cy + halfSize - leg);
    ctx.lineTo(cx - halfSize, cy + halfSize);
    ctx.lineTo(cx - halfSize + leg, cy + halfSize);
    // Bottom-right
    ctx.moveTo(cx + halfSize - leg, cy + halfSize);
    ctx.lineTo(cx + halfSize, cy + halfSize);
    ctx.lineTo(cx + halfSize, cy + halfSize - leg);
    ctx.stroke();
  }

  function drawReticleNode(cx, cy, r, angle) {
    ctx.save();
    ctx.translate(cx, cy);
    ctx.rotate(angle);

    // Outer dashed ring
    ctx.strokeStyle = 'rgba(51, 92, 129, 0.17)';
    ctx.lineWidth = 1;
    ctx.setLineDash([4, 6]);
    ctx.beginPath();
    ctx.arc(0, 0, r, 0, Math.PI * 2);
    ctx.stroke();
    ctx.setLineDash([]);

    // Inner precision ticks at cardinal directions
    ctx.strokeStyle = 'rgba(113, 113, 122, 0.22)';
    const inner = r * 0.52;
    const outer = r * 0.82;
    ctx.beginPath();
    ctx.moveTo(-outer, 0); ctx.lineTo(-inner, 0);
    ctx.moveTo(inner, 0); ctx.lineTo(outer, 0);
    ctx.moveTo(0, -outer); ctx.lineTo(0, -inner);
    ctx.moveTo(0, inner); ctx.lineTo(0, outer);
    ctx.stroke();

    // Small center pip
    ctx.fillStyle = 'rgba(51, 92, 129, 0.24)';
    ctx.beginPath();
    ctx.arc(0, 0, 1.75, 0, Math.PI * 2);
    ctx.fill();

    ctx.restore();
  }

  function drawVectorNode(cx, cy, length, angle) {
    ctx.save();
    ctx.translate(cx, cy);
    ctx.rotate(angle);

    ctx.strokeStyle = 'rgba(113, 113, 122, 0.16)';
    ctx.lineWidth = 1;
    ctx.beginPath();
    ctx.moveTo(-length * 0.5, 0);
    ctx.lineTo(length * 0.5, 0);
    ctx.stroke();

    // Calibration ticks along the telemetry line
    ctx.strokeStyle = 'rgba(51, 92, 129, 0.22)';
    for (let i = -2; i <= 2; i++) {
      const x = (i / 2) * (length * 0.36);
      const tickH = i === 0 ? 7 : 4;
      ctx.beginPath();
      ctx.moveTo(x, -tickH);
      ctx.lineTo(x, tickH);
      ctx.stroke();
    }

    ctx.restore();
  }

  function drawFrame(animate) {
    ctx.clearRect(0, 0, width, height);

    if (animate) {
      pointer.x += (pointer.targetX - pointer.x) * 0.075;
      pointer.y += (pointer.targetY - pointer.y) * 0.075;
      if (pointer.active) {
        if (pointer.smoothClientX < 0) {
          pointer.smoothClientX = pointer.clientX;
          pointer.smoothClientY = pointer.clientY;
        } else {
          pointer.smoothClientX += (pointer.clientX - pointer.smoothClientX) * 0.14;
          pointer.smoothClientY += (pointer.clientY - pointer.smoothClientY) * 0.14;
        }
      }
    }

    const offsetX = pointer.x - 0.5;
    const offsetY = pointer.y - 0.5;

    // Layer 1: Parallax architectural grid + horizon ticks
    const gridGap = 96;
    const shiftX = ((-offsetX * 18) % gridGap + gridGap) % gridGap;
    const shiftY = ((-offsetY * 18) % gridGap + gridGap) % gridGap;

    ctx.strokeStyle = 'rgba(113, 113, 122, 0.08)';
    ctx.lineWidth = 1;
    ctx.beginPath();
    for (let x = shiftX; x < width; x += gridGap) {
      ctx.moveTo(x, 0);
      ctx.lineTo(x, height);
    }
    for (let y = shiftY; y < height; y += gridGap) {
      ctx.moveTo(0, y);
      ctx.lineTo(width, y);
    }
    ctx.stroke();

    // Subtle cobalt intersection cross-ticks on every second grid crossing
    ctx.strokeStyle = 'rgba(51, 92, 129, 0.16)';
    ctx.beginPath();
    for (let gx = shiftX; gx < width; gx += gridGap * 2) {
      for (let gy = shiftY; gy < height; gy += gridGap * 2) {
        ctx.moveTo(gx - 4, gy);
        ctx.lineTo(gx + 4, gy);
        ctx.moveTo(gx, gy - 4);
        ctx.lineTo(gx, gy + 4);
      }
    }
    ctx.stroke();

    // Layer 2: Drifting minimalist automotive telemetry reticles & horizon lines
    for (const node of nodes) {
      if (animate) {
        node.x += node.vx;
        node.y += node.vy;
        node.angle += node.va;
        if (node.x < -0.05) node.x = 1.05;
        if (node.x > 1.05) node.x = -0.05;
        if (node.y < -0.05) node.y = 1.05;
        if (node.y > 1.05) node.y = -0.05;
      }

      const px = node.x * width - offsetX * node.depth;
      const py = node.y * height - offsetY * node.depth;

      if (node.kind === 'reticle') {
        drawReticleNode(px, py, node.r, node.angle);
      } else if (node.kind === 'bracket') {
        drawBracketBox(px, py, node.r, 8, 'rgba(113, 113, 122, 0.22)');
      } else if (node.kind === 'vector') {
        drawVectorNode(px, py, node.r, node.angle);
      }
    }

    // Layer 3: Subtle mouse-following crosshair reticle (desktop fine pointer only)
    if (animate && pointer.active && !coarsePointerQuery.matches && pointer.smoothClientX >= 0) {
      const mx = pointer.smoothClientX;
      const my = pointer.smoothClientY;
      drawBracketBox(mx, my, 22, 6, 'rgba(51, 92, 129, 0.26)');

      ctx.strokeStyle = 'rgba(51, 92, 129, 0.14)';
      ctx.lineWidth = 1;
      ctx.beginPath();
      ctx.moveTo(mx - 34, my); ctx.lineTo(mx - 26, my);
      ctx.moveTo(mx + 26, my); ctx.lineTo(mx + 34, my);
      ctx.moveTo(mx, my - 34); ctx.lineTo(mx, my - 26);
      ctx.moveTo(mx, my + 26); ctx.lineTo(mx, my + 34);
      ctx.stroke();
    }
  }

  function tick() {
    if (document.hidden || reducedMotionQuery.matches) {
      rafId = null;
      return;
    }
    drawFrame(true);
    rafId = window.requestAnimationFrame(tick);
  }

  function startLoop() {
    if (reducedMotionQuery.matches) {
      drawFrame(false);
      return;
    }
    if (!rafId && !document.hidden) {
      rafId = window.requestAnimationFrame(tick);
    }
  }

  window.addEventListener('resize', () => {
    resize();
    if (reducedMotionQuery.matches) drawFrame(false);
  });

  window.addEventListener('pointermove', (e) => {
    if (!width || !height) return;
    pointer.targetX = Math.max(0, Math.min(1, e.clientX / width));
    pointer.targetY = Math.max(0, Math.min(1, e.clientY / height));
    pointer.clientX = e.clientX;
    pointer.clientY = e.clientY;
    pointer.active = e.pointerType !== 'touch';
  }, { passive: true });

  window.addEventListener('pointerleave', () => {
    pointer.active = false;
    pointer.targetX = 0.5;
    pointer.targetY = 0.5;
  });

  document.addEventListener('visibilitychange', () => {
    if (document.hidden && rafId) {
      window.cancelAnimationFrame(rafId);
      rafId = null;
    } else if (!document.hidden) {
      startLoop();
    }
  });

  reducedMotionQuery.addEventListener('change', () => {
    if (rafId) {
      window.cancelAnimationFrame(rafId);
      rafId = null;
    }
    startLoop();
  });

  resize();
  startLoop();
})();
