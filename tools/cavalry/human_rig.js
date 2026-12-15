// The NixUra human, shared by every scene that uses him (human.js, card_barbell.js). Loaded by the scene file:
//   eval(api.readFromFile(NX_ROOT + "human_rig.js"));  var H = buildHuman({ ... });
// Design space as in lib.js. Set CFG.S / CFG.YC before calling.
var HUMAN_PAL = {
  skin:   { b: "#AE445A", s: "#862549" },
  top:    { b: "#F39F5A", s: "#D9772B", r: "#FBD0A8" },
  shorts: { b: "#451952", s: "#2E1238" },
  hair:   { b: "#2E1238" },
  shoe:   { b: "#E8BCB9", s: "#B98A93" },
  plate:  { b: "#451952", s: "#2E1238" },
  bar:    { b: "#E8BCB9", s: "#9C7F92" },
};
// Arm poses (absolute angles in design degrees, clockwise from +x, y down) shared by every scene.
var ARM_REST = { a1: 84, a2: 93, bic: 0.85 };   // relaxed: slight elbow bend, hand near the thigh
var ARM_FWD = { a1: 81, a2: 106, bic: 0.95 }, ARM_BACK = { a1: 88, a2: 89, bic: 0.85 };   // walk swing

function keyArm(arm, f, p, lag) {           // lag: forearm trails the upper arm (overlapping action)
  keyR(arm.sh, f, -p.a1);
  keyR(arm.el, f + (lag || 0), -(p.a2 - p.a1));
  key(arm.bic, f, { "scale.y": p.bic, "scale.x": p.bx || 1 });
  key(arm.dl, f, { "scale.x": p.dl || 1, "scale.y": p.dl || 1 });
}

// o: { dumbbells (hand weights, default true), jointLegs (thigh + shin with a knee, for squats; default false),
//      behindTorso(upper) (draws props between the neck and the shirt, e.g. a barbell on the traps) }
function buildHuman(o) {
  o = o || {};
  var PAL = HUMAN_PAL;
  var rootPv = pivot("figure", null, 0, Y(380)), root = rootPv.inner;
  var shadow = shape(ellipsePath(0, Y(382), U(44), U(6.5)), "floor_shadow", "#130F2A", root);
  // squat: lowers the whole body (the legs bend to keep the feet planted). body: walk bob and sway.
  var squat = nul("squat", root, 0, 0);
  if (o.behindBody) o.behindBody(squat);   // props behind the whole body (the back half of a jump rope)
  var body = nul("body", squat, 0, 0);

  var LEGS = [], KNEES = [];
  [1, -1].forEach(function (sd) {
    var sideOuter = nul("leg_" + (sd > 0 ? "r" : "l"), body, 0, 0);
    api.set(sideOuter, { "scale.x": sd });
    var legPv = pivot("hip", sideOuter, X(10), Y(294)), side = legPv.inner;
    LEGS.push(legPv);
    if (!o.jointLegs) {
      // One smooth outline (no knee seam), shadow on the outer edge. Tops start at y 302, well inside the shorts.
      var inner = [[9, 378], [8.4, 368], [8, 356], [8.6, 346], [7.4, 336], [4.8, 322], [3.6, 311], [3.6, 302]];
      var outer = [[15, 302], [18.4, 310], [19.6, 321], [16.8, 336], [17.6, 347], [17.2, 360], [15.2, 371], [14.4, 378]];
      shape(smoothD(outer.concat(inner)), "leg_shadow", PAL.skin.s, side);
      shape(smoothD(outer.map(function (q) { return [q[0] - 2.6, q[1]]; }).concat(inner)), "leg", PAL.skin.b, side);
      softBall("shoe", side, X(13), Y(380), U(8), U(3.8), PAL.shoe);
      return;
    }
    // Thigh + shin, same widths as the smooth leg. The thigh's length shape sits in its own null so it can
    // foreshorten (a squatting thigh points at the camera) without stretching the shin. The ankle null cancels the
    // leg's rotation, so the shoe stays flat on the floor.
    var hip = nul("thigh", side, X(LEG_HIP[0]), Y(LEG_HIP[1]));
    var thighLen = nul("thigh_len", hip, 0, 0);
    celLimb("thigh", thighLen, LEG_T, 6, 4.9, 0.8, 0.4, 0.4, 0.7, PAL.skin);
    // This leg's half of the shorts rides on the thigh, so the leg opening swings out and shortens with it. Its top
    // tucks under the waist piece drawn later. Shade on the start side, like the rest of the shorts.
    var cuff = [[3.4, 297], [14, 292], [21, 306], [23, 320], [3.2, 318.6]];
    var shaded = sd > 0 ? [[3.4, 297], [12, 292], [18.6, 306], [20.2, 318.6], [3.2, 316.8]]
                        : [[5.6, 297], [14, 292], [21, 306], [23, 318.6], [5.4, 316.8]];
    shape(polyPath(toThigh(cuff)), "shorts_leg_shadow", PAL.shorts.s, thighLen);
    shape(polyPath(toThigh(shaded)), "shorts_leg", PAL.shorts.b, thighLen);
    var knee = nul("knee", hip, U(LEG_T), 0);
    celLimb("shin", knee, LEG_SH, 4.9, 2.8, 0.9, 0.6, 0.25, 0.55, PAL.skin);
    var ankle = nul("ankle", knee, U(LEG_SH), 0);
    softBall("shoe", ankle, U(1.3), -U(2), U(8), U(3.8), PAL.shoe);
    KNEES.push({ hip: hip, len: thighLen, knee: knee, ankle: ankle });
  });

  // Shorts. Top edge sits under the shirt hem, so the waist line is one clean edge.
  if (o.jointLegs) {
    // Waist piece only; the leg openings are on the thighs (see above), so they follow the knees. The shade is only on
    // the end side, and the bottom edge matches, so no dark seam runs across the leg openings.
    shape(polyPath(D([[-13.5, 280], [13.5, 280], [18, 298], [5, 303], [0, 308], [-5, 303], [-18, 298]])), "shorts_shadow", PAL.shorts.s, body);
    shape(polyPath(D([[-13.5, 280], [11.2, 280], [15.6, 298], [5, 303], [0, 308], [-5, 303], [-18, 298]])), "shorts", PAL.shorts.b, body);
  } else {
    var shortsOuter = [[-13.5, 280], [13.5, 280], [23, 320], [3.2, 318], [0, 308], [-3.2, 318], [-23, 320]];
    shape(polyPath(D(shortsOuter)), "shorts_shadow", PAL.shorts.s, body);
    shape(polyPath(D([[-13.5, 280], [11.2, 280], [20.2, 318.6], [3.2, 316.8], [0, 307], [-3.2, 316.8], [-23, 318.6]])), "shorts", PAL.shorts.b, body);
  }

  var upper = nul("upper", body, 0, 0);
  if (o.behindTorso) o.behindTorso(upper);
  // Neck runs down behind the shirt and widens at the base (concave slope into the shoulders).
  shape(polyPath(D([[-5.5, 190], [5.5, 190], [5.5, 199.5], [6, 202.5], [7.3, 205], [9.5, 207], [9.5, 224], [-9.5, 224], [-9.5, 207], [-7.3, 205], [-6, 202.5], [-5.5, 199.5]])), "neck_shadow", PAL.skin.s, upper);
  shape(polyPath(D([[-5.5, 190], [3, 190], [3, 199.5], [3.3, 202.5], [4.1, 205], [5.6, 207], [5.6, 224], [-9.5, 224], [-9.5, 207], [-7.3, 205], [-6, 202.5], [-5.5, 199.5]])), "neck", PAL.skin.b, upper);
  shape(DPath().M(-5.5, 191).L(5.5, 191).L(5.5, 196.5).Q(0, 200.5, -5.5, 196.5).Z(), "chin_shadow", PAL.skin.s, upper);

  var chest = nul("chest", upper, 0, Y(250));          // widens during a flex and breathes
  // v: how far this layer's V-neck opening is pushed out (a thin darker band lines the V like a collar).
  function torsoPath(insR, insL, insT, v) {
    var d = DPath();
    d.M(-7, 205 + insT).Q(-16.25 + insL, 206 + insT, -25 + insL, 214 + insT * 0.5)
     .C(-27 + insL, 231, -15 + insL * 0.5, 256, -15.5 + insL * 0.5, 287)
     .L(15.5 - insR, 287)
     .C(15 - insR, 256, 27 - insR, 231, 25 - insR, 214).Q(16.25 - insR * 0.5, 206 + insT, 7, 205 + insT)
     .Q(3.4, 214.5 + v, 0, 217 + v).Q(-3.4, 214.5 + v, -7, 205 + insT);
    return d.Z();
  }
  [["torso_shadow", 0, 0, 0, 0, PAL.top.s], ["torso_rim", 2.6, 0, 0, 1.4, PAL.top.r], ["torso", 2.6, 1.1, 1.1, 1.4, PAL.top.b]].forEach(function (t) {
    var id = shape(torsoPath(t[1], t[2], t[3], t[4]), t[0], t[5], chest);
    api.set(id, { "position.y": -Y(250) });
  });
  var headPv = pivot("head", upper, X(0), Y(196)), head = headPv.inner;
  softBall("head", head, X(0), Y(183), U(11.5), U(12.2), PAL.skin);
  (function hair() {
    var p = new cavalry.Path(), Rr = 12.8, n = 18;
    for (var i = 0; i <= n; i++) {
      var a = (192 + (348 - 192) * i / n) * Math.PI / 180, x = Rr * Math.cos(a), y = 183 + Rr * Math.sin(a);
      if (i === 0) p.moveTo(X(x), Y(y)); else p.lineTo(X(x), Y(y));
    }
    p.cubicTo(X(6), Y(176), X(2), Y(178.5), X(-2), Y(178));
    p.cubicTo(X(-6), Y(177.5), X(-9), Y(179), X(-12), Y(181));
    p.close();
    shape(p, "hair", PAL.hair.b, head);
  })();

  // Arms: right, then mirrored left.
  var ARMS = [];
  [1, -1].forEach(function (sd) {
    var side = nul("arm_" + (sd > 0 ? "r" : "l"), upper, 0, 0);
    api.set(side, { "scale.x": sd });
    var sh = nul("shoulder", side, X(21), Y(215));
    celLimb("upperarm", sh, 29, 8.4, 5.6, 1.4, 2.6, 0.32, 0.62, PAL.skin);
    // Shoulder cap over the upper arm, under the bicep (shoulder mound, small dip, bicep peak).
    var dl = nul("deltoid_pv", sh, U(1.8), U(1));
    shape(ellipsePath(U(0.8), -U(0.6), U(8.6), U(6.8)), "deltoid_shadow", PAL.skin.s, dl);
    shape(ellipsePath(0, U(0.5), U(8.2), U(6.4)), "deltoid", PAL.skin.b, dl);
    // Bicep: a teardrop that grows from the arm's centre line (scale.y).
    var BICEP = [[6.5, 0], [8.5, 2.6], [11.5, 4.5], [15, 5.2], [18.5, 4.9], [21.5, 3.4], [23.8, 1], [23.5, -1.6], [15, -2.8], [8, -1.6]];
    var bic = nul("bicep_pv", sh, 0, U(0.2));
    shape(smoothPath(BICEP.map(function (q) { return [U(q[0] + 1.3), U(q[1] - 0.3)]; })), "bicep_shadow", PAL.skin.s, bic);
    shape(smoothPath(BICEP.map(function (q) { return [U(q[0]), U(q[1])]; })), "bicep", PAL.skin.b, bic);
    var el = nul("elbow", sh, U(29), 0);
    celLimb("forearm", el, 25, 5, 3.6, 2.2, 1, 0.24, 0.5, PAL.skin);
    var wr = nul("wrist", el, U(25), 0);
    var shine = [];
    [62, 90, 118].forEach(function (deg, i) {
      var holder = nul("shine" + i, sh, U(15.5), U(16));
      api.set(holder, R(deg));
      var line = shape(polyPath([[U(7), -U(0.9)], [U(14), -U(0.9)], [U(14), U(0.9)], [U(7), U(0.9)]]), "shine_line" + i, "#E8BCB9", holder);
      api.set(line, { "scale.x": 0, "scale.y": 0 });   // hidden by scale: Cavalry's Lottie export drops opacity keys
      shine.push(line);
    });
    var db = null;   // own null, so a scene can hide the hand weight (scale) when he lets go of it
    if (o.dumbbells !== false) {
      db = nul("dumbbell", wr, 0, 0);
      dumbbellShapes(db, PAL);
    }
    softBall("fist", wr, 0, 0, U(5), U(5.3), PAL.skin);
    ARMS.push({ sh: sh, el: el, wr: wr, bic: bic, dl: dl, shine: shine, db: db });
  });

  if (o.inFront) o.inFront(squat);   // props over the whole body (the front half of a jump rope)
  return { rootPv: rootPv, root: root, shadow: shadow, squat: squat, body: body, upper: upper, chest: chest, headPv: headPv,
           LEGS: LEGS, KNEES: KNEES, ARMS: ARMS, PAL: PAL };
}

// A hand weight around the parent's origin: bar along local y, a plate at each end.
function dumbbellShapes(parent, PAL) {
  celRect("bar", parent, -U(1.6), U(1.6), -U(14), U(14), PAL.bar);
  [1, -1].forEach(function (m) { celRect("plate", parent, -U(8), U(8), U(12 * m - 2.8), U(12 * m + 2.8), PAL.plate); });
}
// Where a hand is (design units, standing figure at x 0, no bob) for absolute arm angles a1, a2; side 1 = right, -1 = left.
function handAt(a1, a2, side) {
  var r = Math.PI / 180;
  return [side * (21 + 29 * Math.cos(a1 * r) + 25 * Math.cos(a2 * r)), 215 + 29 * Math.sin(a1 * r) + 25 * Math.sin(a2 * r)];
}

// ---------- jointed legs: squat pose ----------
var LEG_HIP = [9.5, 300], LEG_ANKLE = [11.7, 378], LEG_T = 40, LEG_SH = 38;
// Leg angles for a body lowered by d design units, feet planted. Front view: the thigh foreshortens (it points at the
// camera) and the knee pushes out over the toes. Returns { th: thigh angle, f: thigh length factor, sh: shin angle }.
function squatLeg(d) {
  var f = 1 - 0.35 * Math.min(1, Math.max(0, d) / 22);
  var hx = LEG_HIP[0], hy = LEG_HIP[1], ax = LEG_ANKLE[0], ay = LEG_ANKLE[1] - d;
  var bx = ax - hx, by = ay - hy, b = Math.sqrt(bx * bx + by * by), t = LEG_T * f;
  var c = (t * t + b * b - LEG_SH * LEG_SH) / (2 * t * b);
  var A = Math.acos(Math.max(-1, Math.min(1, c)));
  var th = Math.atan2(by, bx) - A;                              // bend toward +x (outward)
  var kx = hx + t * Math.cos(th), ky = hy + t * Math.sin(th);
  var sh = Math.atan2(ay - ky, ax - kx);
  return { th: th * 180 / Math.PI, f: f, sh: sh * 180 / Math.PI };
}
// Design points (standing pose) -> the thigh null's local Cavalry units (x along the bone, +y outward).
function toThigh(pts) {
  var a = squatLeg(0).th * Math.PI / 180, c = Math.cos(a), s = Math.sin(a);
  return pts.map(function (q) {
    var dx = q[0] - LEG_HIP[0], dy = q[1] - LEG_HIP[1];
    return [U(dx * c + dy * s), U(dx * s - dy * c)];
  });
}
// Key the squat at frame f: lowers the body by d design units (plus an optional sideways shake) and bends both legs.
function keySquat(H, f, d, shakeX) {
  var p = squatLeg(d);
  key(H.squat, f, { "position.y": -U(d), "position.x": U(shakeX || 0) });
  H.KNEES.forEach(function (k) {
    keyR(k.hip, f, -p.th);
    key(k.len, f, { "scale.x": p.f });
    key(k.knee, f, { "position.x": U(LEG_T * p.f) });
    keyR(k.knee, f, -(p.sh - p.th));
    keyR(k.ankle, f, p.sh);
  });
}
// Squat keys sampled every frame from depth(frame) (and shake(frame)), then made linear so the motion follows the
// curve exactly (eased Bezier keys every frame would stutter).
function squatTrack(H, from, to, depth, shake) {
  for (var f = from; f <= to; f++) keySquat(H, f, depth(f), shake ? shake(f) : 0);
}
function linearizeSquat(H) {
  linearize(H.squat, "position.y"); linearize(H.squat, "position.x");
  H.KNEES.forEach(function (k) {
    linearize(k.hip, RK); linearize(k.len, "scale.x"); linearize(k.knee, "position.x");
    linearize(k.knee, RK); linearize(k.ankle, RK);
  });
}

// ---------- card scenes (720x360, see card_*.js) ----------
var CARD_W = 720, CARD_H = 360, CARD_OFF = 420;   // CARD_OFF: start/end x, fully outside the card
function cardSetup(end) { CFG.S = 1.3; CFG.YC = 255; setupComp(CARD_W, CARD_H, end, "#262248"); }
// Every card scene walks in on the same frames and walks off the same way, so the app can share one layout table
// (WorkoutCardSceneLayout.kt): in over frames 0..52, off over 44 frames from the scene's own start frame.
function swing(H, noArms) {
  return noArms ? null : function (f0, i, half, sw) { keyArm(H.ARMS[1 - sw], f0 + half, ARM_FWD, 2); keyArm(H.ARMS[sw], f0 + half, ARM_BACK, 2); };
}
// Walk in from the start side to the centre: frames 0..52 (4 steps of 10 + settle). noArms: keep the arms' own keys.
function cardWalkIn(H, noArms) {
  if (!noArms) H.ARMS.forEach(function (a) { keyArm(a, 0, ARM_REST); });
  return strideWalk({ root: H.rootPv, body: H.body, upper: H.upper, head: H.headPv.outer, legs: H.LEGS, legLen: 78,
    fromX: -CARD_OFF, steps: 4, stepLen: 10, lift: 6, bob: U(1.7), sway: U(0.9), tilt: 1.3, lean: 2, onStep: swing(H, noArms) });
}
// Walk off through the end side from frame f (4 steps of 11 = 44 frames). Returns the last frame.
function cardWalkOut(H, f, noArms) {
  var t = T0; T0 = f;
  strideWalk({ root: H.rootPv, body: H.body, upper: H.upper, head: H.headPv.outer, legs: H.LEGS, legLen: 78,
    fromX: 0, toX: CARD_OFF, depart: true, steps: 4, stepLen: 11, lift: 6, bob: U(1.7), sway: U(0.9), tilt: 1.3, lean: 2,
    onStep: swing(H, noArms) });
  T0 = t;
  return f + 44;
}
// Two sweat drops at the temples, hidden by scale (the Lottie export drops opacity keys). keySweat pops them at f0, f0+gap.
function addSweat(H) {
  return [1, -1].map(function (sd) {
    var holder = nul("sweat_" + (sd > 0 ? "r" : "l"), H.headPv.inner, X(13 * sd), Y(180));
    var d = shape(smoothL([[0, -6.4], [3.8, -1.2], [3, 2.4], [0, 3.8], [-3, 2.4], [-3.8, -1.2]], 0.9), "sweat", "#BFE3F2", holder);
    api.set(d, { "scale.x": 0, "scale.y": 0 });
    return { holder: holder, drop: d, sd: sd, x: X(13 * sd), y: Y(180) };
  });
}
function keySweat(drops, f0, gap) {
  drops.forEach(function (d, i) {
    var a = f0 + i * gap;
    keys(d.drop, "scale.x", [[a, 0], [a + 2, 1], [a + 12, 1], [a + 15, 0]]);
    keys(d.drop, "scale.y", [[a, 0], [a + 2, 1], [a + 12, 1], [a + 15, 0]]);
    keys(d.holder, "position.x", [[a, d.x], [a + 15, d.x + U(14 * d.sd)]]);
    keys(d.holder, "position.y", [[a, d.y], [a + 5, d.y + U(5)], [a + 15, d.y - U(12)]]);
  });
}
