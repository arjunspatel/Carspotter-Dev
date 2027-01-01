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

  // Drifting automotive telemetry primitives (reticles, corner brackets, calibration vectors)
  const primitives = [
    { kind: 'reticle', x: 0.11, y: 0.20, r: 48, vx: 0.000024, vy: -0.000014, depth: 34, angle: 0.2, va: 0.00055 },
    { kind: 'reticle', x: 0.88, y: 0.24, r: 62, vx: -0.000018, vy: 0.000018, depth: 48, angle: 1.1, va: -0.00042 },
    { kind: 'reticle', x: 0.82, y: 0.78, r: 40, vx: -0.000016, vy: -0.000020, depth: 28, angle: 0.7, va: 0.00060 },
    { kind: 'reticle', x: 0.14, y: 0.82, r: 32, vx: 0.000020, vy: -0.000012, depth: 24, angle: 2.0, va: -0.00048 },
    { kind: 'bracket', x: 0.22, y: 0.64, r: 30, vx: 0.000018, vy: 0.000014, depth: 36, angle: 0, va: 0 },
    { kind: 'bracket', x: 0.54, y: 0.14, r: 26, vx: -0.000014, vy: 0.000016, depth: 26, angle: 0, va: 0 },
    { kind: 'bracket', x: 0.66, y: 0.86, r: 24, vx: 0.000012, vy: -0.000015, depth: 32, angle: 0, va: 0 },
    { kind: 'vector', x: 0.28, y: 0.44, r: 124, vx: 0.000028, vy: 0.000008, depth: 42, angle: -0.18, va: 0 },
    { kind: 'vector', x: 0.72, y: 0.52, r: 136, vx: -0.000024, vy: -0.000010, depth: 50, angle: 0.14, va: 0 },
    { kind: 'vector', x: 0.46, y: 0.76, r: 108, vx: 0.000020, vy: -0.000007, depth: 38, angle: 0.06, va: 0 }
  ];

  // Connected drifting telemetry nodes (site-wide constellation feel)
  const constellationNodes = [
    { x: 0.06, y: 0.14, vx: 0.00009, vy: 0.00004, depth: 22, r: 2.3 },
    { x: 0.18, y: 0.30, vx: -0.00007, vy: 0.00006, depth: 34, r: 2.0 },
    { x: 0.08, y: 0.52, vx: 0.00008, vy: -0.00005, depth: 28, r: 2.2 },
    { x: 0.15, y: 0.72, vx: 0.00006, vy: 0.00007, depth: 40, r: 2.5 },
    { x: 0.26, y: 0.18, vx: -0.00008, vy: 0.00005, depth: 26, r: 2.0 },
    { x: 0.34, y: 0.86, vx: 0.00007, vy: -0.00006, depth: 44, r: 2.4 },
    { x: 0.42, y: 0.24, vx: 0.00005, vy: 0.00008, depth: 30, r: 2.0 },
    { x: 0.48, y: 0.58, vx: -0.00006, vy: -0.00007, depth: 36, r: 2.2 },
    { x: 0.58, y: 0.10, vx: 0.00007, vy: 0.00005, depth: 24, r: 2.1 },
    { x: 0.62, y: 0.38, vx: -0.00008, vy: 0.00004, depth: 42, r: 2.4 },
    { x: 0.68, y: 0.72, vx: 0.00006, vy: -0.00005, depth: 32, r: 2.1 },
    { x: 0.78, y: 0.16, vx: -0.00005, vy: 0.00008, depth: 28, r: 2.3 },
    { x: 0.84, y: 0.42, vx: -0.00009, vy: -0.00004, depth: 46, r: 2.5 },
    { x: 0.92, y: 0.28, vx: -0.00007, vy: 0.00006, depth: 34, r: 2.2 },
    { x: 0.94, y: 0.64, vx: 0.00005, vy: -0.00008, depth: 38, r: 2.0 },
    { x: 0.86, y: 0.88, vx: -0.00006, vy: -0.00005, depth: 26, r: 2.2 },
    { x: 0.24, y: 0.92, vx: 0.00008, vy: -0.00004, depth: 32, r: 2.1 },
    { x: 0.52, y: 0.90, vx: -0.00007, vy: -0.00003, depth: 30, r: 2.0 }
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
    ctx.moveTo(cx - halfSize, cy - halfSize + leg);
    ctx.lineTo(cx - halfSize, cy - halfSize);
    ctx.lineTo(cx - halfSize + leg, cy - halfSize);

    ctx.moveTo(cx + halfSize - leg, cy - halfSize);
    ctx.lineTo(cx + halfSize, cy - halfSize);
    ctx.lineTo(cx + halfSize, cy - halfSize + leg);

    ctx.moveTo(cx - halfSize, cy + halfSize - leg);
    ctx.lineTo(cx - halfSize, cy + halfSize);
    ctx.lineTo(cx - halfSize + leg, cy + halfSize);

    ctx.moveTo(cx + halfSize - leg, cy + halfSize);
    ctx.lineTo(cx + halfSize, cy + halfSize);
    ctx.lineTo(cx + halfSize, cy + halfSize - leg);
    ctx.stroke();
  }

  function drawReticleNode(cx, cy, r, angle) {
    ctx.save();
    ctx.translate(cx, cy);
    ctx.rotate(angle);

    ctx.strokeStyle = 'rgba(51, 92, 129, 0.28)';
    ctx.lineWidth = 1;
    ctx.setLineDash([4, 6]);
    ctx.beginPath();
    ctx.arc(0, 0, r, 0, Math.PI * 2);
    ctx.stroke();
    ctx.setLineDash([]);

    ctx.strokeStyle = 'rgba(113, 113, 122, 0.28)';
    const inner = r * 0.50;
    const outer = r * 0.84;
    ctx.beginPath();
    ctx.moveTo(-outer, 0); ctx.lineTo(-inner, 0);
    ctx.moveTo(inner, 0); ctx.lineTo(outer, 0);
    ctx.moveTo(0, -outer); ctx.lineTo(0, -inner);
    ctx.moveTo(0, inner); ctx.lineTo(0, outer);
    ctx.stroke();

    ctx.fillStyle = 'rgba(51, 92, 129, 0.36)';
    ctx.beginPath();
    ctx.arc(0, 0, 2, 0, Math.PI * 2);
    ctx.fill();

    ctx.restore();
  }

  function drawVectorNode(cx, cy, length, angle) {
    ctx.save();
    ctx.translate(cx, cy);
    ctx.rotate(angle);

    ctx.strokeStyle = 'rgba(113, 113, 122, 0.24)';
    ctx.lineWidth = 1;
    ctx.beginPath();
    ctx.moveTo(-length * 0.5, 0);
    ctx.lineTo(length * 0.5, 0);
    ctx.stroke();

    ctx.strokeStyle = 'rgba(51, 92, 129, 0.30)';
    for (let i = -3; i <= 3; i++) {
      const x = (i / 3) * (length * 0.4);
      const tickH = i === 0 ? 8 : 4;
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
      pointer.x += (pointer.targetX - pointer.x) * 0.085;
      pointer.y += (pointer.targetY - pointer.y) * 0.085;
      if (pointer.active) {
        if (pointer.smoothClientX < 0) {
          pointer.smoothClientX = pointer.clientX;
          pointer.smoothClientY = pointer.clientY;
        } else {
          pointer.smoothClientX += (pointer.clientX - pointer.smoothClientX) * 0.16;
          pointer.smoothClientY += (pointer.clientY - pointer.smoothClientY) * 0.16;
        }
      }
    }

    const offsetX = pointer.x - 0.5;
    const offsetY = pointer.y - 0.5;

    // Layer 1: Full-bleed parallax architectural grid + cross-ticks
    const gridGap = 88;
    const shiftX = ((-offsetX * 26) % gridGap + gridGap) % gridGap;
    const shiftY = ((-offsetY * 26) % gridGap + gridGap) % gridGap;

    ctx.strokeStyle = 'rgba(113, 113, 122, 0.13)';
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

    ctx.strokeStyle = 'rgba(51, 92, 129, 0.24)';
    ctx.beginPath();
    for (let gx = shiftX; gx < width; gx += gridGap * 2) {
      for (let gy = shiftY; gy < height; gy += gridGap * 2) {
        ctx.moveTo(gx - 5, gy);
        ctx.lineTo(gx + 5, gy);
        ctx.moveTo(gx, gy - 5);
        ctx.lineTo(gx, gy + 5);
      }
    }
    ctx.stroke();

    // Layer 2: Connected drifting telemetry constellation nodes + cursor links
    const projected = constellationNodes.map((n) => {
      if (animate) {
        n.x += n.vx;
        n.y += n.vy;
        if (n.x < -0.04) n.x = 1.04;
        if (n.x > 1.04) n.x = -0.04;
        if (n.y < -0.04) n.y = 1.04;
        if (n.y > 1.04) n.y = -0.04;
      }
      return {
        px: n.x * width - offsetX * n.depth,
        py: n.y * height - offsetY * n.depth,
        r: n.r
      };
    });

    const maxDist = 175;
    const maxDistSq = maxDist * maxDist;
    ctx.lineWidth = 1;
    for (let i = 0; i < projected.length; i++) {
      const a = projected[i];
      for (let j = i + 1; j < projected.length; j++) {
        const b = projected[j];
        const dx = a.px - b.px;
        const dy = a.py - b.py;
        const dSq = dx * dx + dy * dy;
        if (dSq < maxDistSq) {
          const alpha = (1 - Math.sqrt(dSq) / maxDist) * 0.22;
          ctx.strokeStyle = `rgba(51, 92, 129, ${alpha.toFixed(3)})`;
          ctx.beginPath();
          ctx.moveTo(a.px, a.py);
          ctx.lineTo(b.px, b.py);
          ctx.stroke();
        }
      }
    }

    const hasCursor = animate && pointer.active && !coarsePointerQuery.matches && pointer.smoothClientX >= 0;
    const cursorLinkDist = 205;
    if (hasCursor) {
      for (const a of projected) {
        const dx = a.px - pointer.smoothClientX;
        const dy = a.py - pointer.smoothClientY;
        const dist = Math.hypot(dx, dy);
        if (dist < cursorLinkDist) {
          const alpha = (1 - dist / cursorLinkDist) * 0.34;
          ctx.strokeStyle = `rgba(51, 92, 129, ${alpha.toFixed(3)})`;
          ctx.beginPath();
          ctx.moveTo(a.px, a.py);
          ctx.lineTo(pointer.smoothClientX, pointer.smoothClientY);
          ctx.stroke();
        }
      }
    }

    ctx.fillStyle = 'rgba(51, 92, 129, 0.38)';
    for (const pt of projected) {
      ctx.beginPath();
      ctx.arc(pt.px, pt.py, pt.r, 0, Math.PI * 2);
      ctx.fill();
    }

    // Layer 3: Drifting automotive telemetry reticles, brackets & calibration vectors
    for (const node of primitives) {
      if (animate) {
        node.x += node.vx;
        node.y += node.vy;
        node.angle += node.va;
        if (node.x < -0.06) node.x = 1.06;
        if (node.x > 1.06) node.x = -0.06;
        if (node.y < -0.06) node.y = 1.06;
        if (node.y > 1.06) node.y = -0.06;
      }

      const px = node.x * width - offsetX * node.depth;
      const py = node.y * height - offsetY * node.depth;

      if (node.kind === 'reticle') {
        drawReticleNode(px, py, node.r, node.angle);
      } else if (node.kind === 'bracket') {
        drawBracketBox(px, py, node.r, 8, 'rgba(113, 113, 122, 0.30)');
      } else if (node.kind === 'vector') {
        drawVectorNode(px, py, node.r, node.angle);
      }
    }

    // Layer 4: Smooth desktop mouse-following crosshair reticle
    if (hasCursor) {
      const mx = pointer.smoothClientX;
      const my = pointer.smoothClientY;
      drawBracketBox(mx, my, 24, 6, 'rgba(51, 92, 129, 0.34)');

      ctx.strokeStyle = 'rgba(51, 92, 129, 0.22)';
      ctx.lineWidth = 1;
      ctx.beginPath();
      ctx.moveTo(mx - 38, my); ctx.lineTo(mx - 28, my);
      ctx.moveTo(mx + 28, my); ctx.lineTo(mx + 38, my);
      ctx.moveTo(mx, my - 38); ctx.lineTo(mx, my - 28);
      ctx.moveTo(mx, my + 28); ctx.lineTo(mx, my + 38);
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
