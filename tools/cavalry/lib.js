// Shared helpers for the NixUra workout characters. Loaded by nixura_run.js before a character file.
// Design space: y points down, units are scaled by CFG.S and centred on CFG.YC (vertical) and 0 (horizontal).

var OUT = [];
function log(m) { OUT.push(String(m)); }
var CFG = { S: 2, YC: 277 };
function X(x) { return x * CFG.S; }
function Y(y) { return -(y - CFG.YC) * CFG.S; }
function U(v) { return v * CFG.S; }
var LOG_PATH = "C:/Users/Mega Store/AppData/Roaming/Cavalry/nixura_build_log.txt";
var PREVIEW_DIR = NX_ROOT + "previews/frames";   // git-ignored

function trySet(id, obj) { try { api.set(id, obj); } catch (e) { log("set " + JSON.stringify(obj) + " " + e); } }

var RK = (function () {
  var t = api.create("null", "tmp_probe"), v = api.get(t, "rotation"), k = "rotation";
  if (v !== null && typeof v === "object") k = ("z" in v) ? "rotation.z" : "rotation.x";
  api.deleteLayer(t);
  return k;
})();
function R(v) { var o = {}; o[RK] = v; return o; }

// parent() keeps the world transform; reset the child so its stored values are local.
function adopt(id, parent) {
  api.parent(id, parent);
  api.set(id, { "position.x": 0, "position.y": 0, "scale.x": 1, "scale.y": 1 });
  api.set(id, R(0));
}
function nul(name, parent, x, y) {
  var id = api.create("null", "nx_" + name);
  if (parent) adopt(id, parent);
  api.set(id, { "position.x": x || 0, "position.y": y || 0 });
  return id;
}
function shape(path, name, color, parent) {
  var id = api.createEditable(path, "nx_" + name);
  api.set(id, { "material.materialColor": color });
  if (parent) adopt(id, parent);
  return id;
}

// ---------- paths (Cavalry units unless noted) ----------
var K = 0.5523;
function ellipsePath(cx, cy, rx, ry) {
  var p = new cavalry.Path();
  p.moveTo(cx + rx, cy);
  p.cubicTo(cx + rx, cy + ry * K, cx + rx * K, cy + ry, cx, cy + ry);
  p.cubicTo(cx - rx * K, cy + ry, cx - rx, cy + ry * K, cx - rx, cy);
  p.cubicTo(cx - rx, cy - ry * K, cx - rx * K, cy - ry, cx, cy - ry);
  p.cubicTo(cx + rx * K, cy - ry, cx + rx, cy - ry * K, cx + rx, cy);
  p.close();
  return p;
}
function polyPath(pts) {
  var p = new cavalry.Path();
  p.moveTo(pts[0][0], pts[0][1]);
  for (var i = 1; i < pts.length; i++) p.lineTo(pts[i][0], pts[i][1]);
  p.close();
  return p;
}
// Smooth closed curve through points (Catmull-Rom -> cubic). pts in Cavalry units; tension 1 = standard.
function smoothPath(pts, tension) {
  var t = (tension === undefined ? 1 : tension) / 6, n = pts.length, p = new cavalry.Path();
  p.moveTo(pts[0][0], pts[0][1]);
  for (var i = 0; i < n; i++) {
    var p0 = pts[(i - 1 + n) % n], p1 = pts[i], p2 = pts[(i + 1) % n], p3 = pts[(i + 2) % n];
    p.cubicTo(p1[0] + (p2[0] - p0[0]) * t, p1[1] + (p2[1] - p0[1]) * t,
              p2[0] - (p3[0] - p1[0]) * t, p2[1] - (p3[1] - p1[1]) * t, p2[0], p2[1]);
  }
  p.close();
  return p;
}
// Design-space helpers: lists of [x, y] in design units (y down).
function D(pts) { return pts.map(function (q) { return [X(q[0]), Y(q[1])]; }); }
function L(pts) { return pts.map(function (q) { return [U(q[0]), -U(q[1])]; }); }   // local (relative), y down
function smoothD(pts, tension) { return smoothPath(D(pts), tension); }
function smoothL(pts, tension) { return smoothPath(L(pts), tension); }
function DPath() {
  var p = new cavalry.Path(), cx = 0, cy = 0;
  return {
    M: function (x, y) { p.moveTo(X(x), Y(y)); cx = x; cy = y; return this; },
    L: function (x, y) { p.lineTo(X(x), Y(y)); cx = x; cy = y; return this; },
    C: function (a, b, c, d, x, y) { p.cubicTo(X(a), Y(b), X(c), Y(d), X(x), Y(y)); cx = x; cy = y; return this; },
    Q: function (qx, qy, x, y) {
      return this.C(cx + 2 / 3 * (qx - cx), cy + 2 / 3 * (qy - cy), x + 2 / 3 * (qx - x), y + 2 / 3 * (qy - y), x, y);
    },
    Z: function () { p.close(); return p; },
  };
}
// A limb in its own frame: bone along +x from 0 to len; +y is the "top" side. Design units in.
function limbPath(len, t0, t1, b0, b1, bt, bb, i0, i1) {
  len = U(len); t0 = U(t0); t1 = U(t1); b0 = U(b0); b1 = U(b1); bt = U(bt); bb = U(bb);
  var p = new cavalry.Path(), k1 = (t1 + b1) / 2 * 1.33, k0 = (t0 + b0) / 2 * 1.33;
  p.moveTo(0, t0);
  p.cubicTo(len * i0, t0 + bt, len * i1, t1 + bt * 0.7, len, t1);
  p.cubicTo(len + k1, t1, len + k1, -b1, len, -b1);
  p.cubicTo(len * i1, -b1 - bb, len * i0, -b0 - bb, 0, -b0);
  p.cubicTo(-k0, -b0, -k0, t0, 0, t0);
  p.close();
  return p;
}
// Two-tone limb: shadow band on the under (-y) side.
function celLimb(name, parent, len, w0, w1, bt, bb, i0, i1, pal, shade) {
  var sh = shade === undefined ? 2.6 : shade;
  if (pal.o) { var ow = pal.ow || 1.2; shape(limbPath(len, w0 + ow, w1 + ow, w0 + ow, w1 + ow, bt, bb, i0, i1), name + "_outline", pal.o, parent); }
  shape(limbPath(len, w0, w1, w0, w1, bt, bb, i0, i1), name + "_shadow", pal.s, parent);
  return shape(limbPath(len, w0, w1, w0 - sh, w1 - sh, bt, bb, i0, i1), name, pal.b, parent);
}
// Shadow + base ball (base shifted toward the light at top-start). Cavalry units.
function softBall(name, parent, cx, cy, rx, ry, pal, k) {
  k = k === undefined ? U(1.6) : k;
  var f = ry / rx;
  if (pal.o) { var ow = U(pal.ow || 1.2); shape(ellipsePath(cx, cy, rx + ow, ry + ow), name + "_outline", pal.o, parent); }
  shape(ellipsePath(cx, cy, rx, ry), name + "_shadow", pal.s, parent);
  return shape(ellipsePath(cx - k * 0.45, cy + k * 0.55 * f, rx - k * 0.7, ry - k * 0.7 * f), name, pal.b, parent);
}
function celRect(name, parent, x0, x1, y0, y1, pal) {
  shape(polyPath([[x0, y0], [x1, y0], [x1, y1], [x0, y1]]), name + "_shadow", pal.s, parent);
  var sx = x1 - Math.min(U(1.4), (x1 - x0) * 0.35);
  shape(polyPath([[x0, y0], [sx, y0], [sx, y1], [x0, y1]]), name, pal.b, parent);
}
// Four-point sparkle star, Cavalry units, centred at 0.
function starPath(r, inner) {
  var pts = [], n = 8;
  for (var i = 0; i < n; i++) {
    var a = Math.PI / 2 + i * Math.PI / 4, rr = (i % 2 === 0) ? r : r * (inner || 0.28);
    pts.push([rr * Math.cos(a), rr * Math.sin(a)]);
  }
  return smoothPath(pts, 0.25);
}

// ---------- easing ----------
function ease(t) { t = Math.max(0, Math.min(1, t)); return t < 0.5 ? 2 * t * t : 1 - Math.pow(-2 * t + 2, 2) / 2; }
function easeOut(t) { t = Math.max(0, Math.min(1, t)); return 1 - (1 - t) * (1 - t); }
function easeIn(t) { t = Math.max(0, Math.min(1, t)); return t * t; }
// Piecewise curve: list of [frame, value, easing to reach it].
function curve(pts) {
  return function (f) {
    if (f <= pts[0][0]) return pts[0][1];
    for (var i = 1; i < pts.length; i++) {
      if (f <= pts[i][0]) {
        var a = pts[i - 1], b = pts[i], e = b[2] || ease;
        return a[1] + (b[1] - a[1]) * e((f - a[0]) / (b[0] - a[0]));
      }
    }
    return pts[pts.length - 1][1];
  };
}

// ---------- keys ----------
// T0 offsets every key, so a segment (e.g. the workout) can be written from frame 0 and placed after the walk-in.
var T0 = 0;
function key(id, f, obj) { api.keyframe(id, Math.round(f + T0), obj); }
function keyR(id, f, v) { key(id, f, R(v)); }
function keys(id, attr, list) {           // list of [frame, value]
  list.forEach(function (fv) { var o = {}; o[attr] = fv[1]; key(id, fv[0], o); });
}
function keysR(id, list) { list.forEach(function (fv) { key(id, fv[0], R(fv[1])); }); }
function linearize(id, attr) {
  try { api.getKeyframeTimes(id, attr).forEach(function (f) { var o = {}; o[attr] = { frame: f, type: 1 }; api.modifyKeyframe(id, o); }); }
  catch (e) { log("linearize " + e); }
}

// ---------- scene ----------
var COMP = api.getActiveComp();
function setupComp(w, h, endFrame, bg) {
  api.getCompLayers(true).forEach(function (id) { try { api.deleteLayer(id); } catch (e) { } });
  trySet(COMP, { "resolution.x": w, "resolution.y": h });
  trySet(COMP, { "fps": 30 });
  trySet(COMP, { "endFrame": endFrame });
  trySet(COMP, { "backgroundColor": bg });
}
function previews(name, frames, scale) {
  frames.forEach(function (f) {
    try { api.setFrame(f); api.renderPNGFrame(PREVIEW_DIR + "/" + name + "_" + ("000" + f).slice(-3) + ".png", scale || 100); }
    catch (e) { log("png " + f + " " + e); }
  });
  api.setFrame(0);
}
function finish(name) {
  log("built " + api.getCompLayers(false).length + " top layers");
  try { log("saved " + api.saveSceneAs(NX_ROOT + name + ".cv")); } catch (e) { log("save " + e); }
  api.writeToFile(LOG_PATH, OUT.join("\n"), true);
}
// A null that pivots at (px, py) (Cavalry units) while its children keep absolute design coordinates.
function pivot(name, parent, px, py) {
  var outer = nul(name, parent, px, py);
  return { outer: outer, inner: nul(name + "_in", outer, -px, -py), px: px, py: py };
}

// Front-facing cartoon walk from fromX (Cavalry units) to 0.
// o: { root (pivot at the feet), body (bob node), legs: [pivot, pivot], steps, stepLen, lift, bob, lean, waddle, onStep(f0, i, half) }
function walkIn(o) {
  var total = o.steps * o.stepLen, dir = o.fromX < 0 ? 1 : -1, bodyKeys = [];
  keys(o.root.outer, "position.x", [[0, o.fromX], [total * 0.7, o.fromX * 0.22], [total, 0]]);
  linearize(o.root.outer, "position.x");
  keysR(o.root.outer, [[0, -o.lean * dir], [total - 4, -o.lean * dir], [total + 5, o.lean * dir * 0.35], [total + 10, 0]]);
  for (var i = 0; i < o.steps; i++) {
    var f0 = i * o.stepLen, half = o.stepLen / 2, leg = o.legs[i % 2];
    keys(leg.outer, "position.y", [[f0, leg.py], [f0 + half, leg.py + o.lift], [f0 + o.stepLen, leg.py]]);
    bodyKeys.push([f0, 0], [f0 + half, o.bob]);
    if (o.waddle && o.body2) keysR(o.body2, [[f0 + half, (i % 2 ? 1 : -1) * o.waddle]]);
    if (o.onStep) o.onStep(f0, i, half);
  }
  bodyKeys.push([total, 0], [total + 4, -o.bob * 0.5], [total + 9, 0]);
  keys(o.body, "position.y", bodyKeys);
  if (o.waddle && o.body2) keysR(o.body2, [[0, 0], [total, 0]]);
  return total + 10;
}

// Natural front-facing walk (used by the human). Travel speed pulses: slow when a foot lands, fast while it
// swings, then eases out on the last step. Body is highest when the legs pass, hips shift over the standing
// leg, shoulders tilt the other way, the head stays level, and the swinging leg shortens at the hip (a knee bend).
// o: { root, body, upper, head (pivots/nulls), legs: [pivot r, pivot l], legLen (design units), fromX, toX (default 0),
//      depart (true = start from standing and walk away: speed ramps up, no settle), steps, stepLen, lift, bob,
//      sway, tilt, lean, onStep(f0, i, half, swingIdx) }. Frames are relative to T0.
function strideWalk(o) {
  var n = o.steps, L = o.stepLen, total = n * L, to = o.toX || 0, dir = to > o.fromX ? 1 : -1, f, i;
  var v = [], pos = [0], acc = 0, ramp = L * 1.6;
  for (f = 0; f < total; f++) {
    var t = f + 0.5, env = o.depart ? (t < ramp ? 0.5 - 0.5 * Math.cos(Math.PI * t / ramp) : 1)
                                   : (t < total - ramp ? 1 : 0.5 + 0.5 * Math.cos(Math.PI * (t - (total - ramp)) / ramp));
    v.push(env * (1 - 0.3 * Math.cos(2 * Math.PI * t / L)));
  }
  for (f = 0; f < total; f++) { acc += v[f]; pos.push(acc); }
  var px = [];
  for (f = 0; f <= total; f += 2) px.push([f, o.fromX + (to - o.fromX) * pos[f] / acc]);
  if (px[px.length - 1][0] !== total) px.push([total, to]);
  keys(o.root.outer, "position.x", px);
  linearize(o.root.outer, "position.x");
  if (o.depart) keysR(o.root.outer, [[0, 0], [L * 0.8, -o.lean * dir * 0.6], [L * 2, -o.lean * dir], [total, -o.lean * dir]]);
  else keysR(o.root.outer, [[0, -o.lean * dir], [total - L, -o.lean * dir * 0.6], [total + 4, o.lean * dir * 0.3], [total + 11, 0]]);
  var bodyY = [], bodyX = [], upR = [], headR = [];
  for (i = 0; i < n; i++) {
    var f0 = i * L, half = L / 2, sw = i % 2, leg = o.legs[sw], stance = sw ? 1 : -1;   // legs[0] is the +x side
    var k = 1 - o.lift / o.legLen;
    keys(leg.outer, "scale.y", [[f0, 1], [f0 + half * 0.8, k], [f0 + L, 1]]);
    bodyY.push([f0, 0], [f0 + half, o.bob]);
    bodyX.push([f0 + half, stance * o.sway]);
    upR.push([f0 + half, -stance * o.tilt]);
    headR.push([f0 + half, stance * o.tilt * 0.7]);
    if (o.onStep) o.onStep(f0, i, half, sw);
  }
  if (o.depart) bodyY.push([total, 0]); else bodyY.push([total, 0], [total + 4, -o.bob * 0.7], [total + 10, 0]);
  bodyX.unshift([0, 0]); bodyX.push([total, 0]);
  upR.unshift([0, 0]); upR.push([total, 0]);
  headR.unshift([0, 0]); headR.push([total + 3, 0]);
  keys(o.body, "position.y", bodyY);
  keys(o.body, "position.x", bodyX);
  keysR(o.upper, upR);
  keysR(o.head, headR);
  return o.depart ? total : total + 12;
}

// Try to export the active composition as Lottie through the Render Manager (logs what it finds).
function exportLottie(name) {
  try {
    (api.getRenderQueueItems() || []).forEach(function (id) { try { api.deleteLayer(id); } catch (e) { } });
    var rq = api.addRenderQueueItem(COMP), ok = null;
    try { log("gen attrs " + JSON.stringify(api.getGenerators(rq))); } catch (e) { log("gens " + e); }
    ["renderLottie", "lottieRenderer", "renderLottieJSON", "lottie", "renderJSON"].forEach(function (c) {
      if (ok) return;
      try { api.setGenerator(rq, "generator", c); if (api.getCurrentGeneratorType(rq, "generator") === c) ok = c; } catch (e) { }
    });
    log("lottie generator: " + ok + " | filePath=" + JSON.stringify(api.get(rq, "filePath")) + " fileName=" + JSON.stringify(api.get(rq, "fileName")));
    if (!ok) return;
    trySet(rq, { "filePath": NX_ROOT.replace(/\/$/, "") });
    trySet(rq, { "fileName": name });
    var endF = api.get(COMP, "endFrame");
    log("range before " + JSON.stringify(api.get(rq, "frameRange")) + " mode " + JSON.stringify(api.get(rq, "frameRangeMode")) + " comp end " + endF);
    trySet(rq, { "frameRangeMode": 2 });
    trySet(rq, { "frameRange": [0, endF] });
    log("range after " + JSON.stringify(api.get(rq, "frameRange")) + " mode " + JSON.stringify(api.get(rq, "frameRangeMode")));
    try { api.deleteFilePath(NX_ROOT + name + ".json"); } catch (e) { }
    api.render(rq);
    var done = false;
    for (var i = 0; i < 400 && !done; i++) {
      try { done = String(api.readFromFile(NX_ROOT + name + ".json")).length > 100; } catch (e) { }
      if (!done) api.processEvents();
    }
    log("lottie written: " + done);
  } catch (e) { log("lottie " + e); }
}

// Closed outline around a centre line with a tapering width (design units).
function ribbonD(center, w0, w1) {
  var left = [], right = [], n = center.length;
  for (var i = 0; i < n; i++) {
    var a = center[Math.max(0, i - 1)], b = center[Math.min(n - 1, i + 1)];
    var dx = b[0] - a[0], dy = b[1] - a[1], l = Math.sqrt(dx * dx + dy * dy) || 1;
    var w = (w0 + (w1 - w0) * i / (n - 1)) / 2, nx = -dy / l * w, ny = dx / l * w;
    left.push([center[i][0] + nx, center[i][1] + ny]);
    right.unshift([center[i][0] - nx, center[i][1] - ny]);
  }
  return left.concat(right);
}
function scaleAbout(pts, cx, cy, kx, ky) { return pts.map(function (q) { return [cx + (q[0] - cx) * kx, cy + (q[1] - cy) * ky]; }); }
function mirrorPts(half) {   // right half listed top->bottom (x >= 0); returns a full closed outline
  var left = half.slice().reverse().map(function (q) { return [-q[0], q[1]]; });
  return half.concat(left.filter(function (q) { return q[0] !== 0; }));
}
