// Human: walks in from the start side, then 4 alternating dumbbell curls and a double-biceps flex.
// 400x500, 30 fps. Frames 0..WALK = walk-in (play once); WALK..end = workout (loops seamlessly).
CFG.S = 2; CFG.YC = 277;
var PAL = {
  skin:   { b: "#AE445A", s: "#862549" },
  top:    { b: "#F39F5A", s: "#D9772B", r: "#FBD0A8" },
  shorts: { b: "#451952", s: "#2E1238" },
  hair:   { b: "#2E1238" },
  shoe:   { b: "#E8BCB9", s: "#B98A93" },
  plate:  { b: "#451952", s: "#2E1238" },
  bar:    { b: "#E8BCB9", s: "#9C7F92" },
};
// One seamless loop: walk in from the start side, work out, walk off the end side. First and last frames are
// both empty (figure off-screen), so the file can repeat forever in the background.
var WALK = 5 * 13 + 12;   // strideWalk: steps * stepLen + settle
var WORK = 186;           // curls + flex
var BREATHE = 14;          // short breath after the flex, before he leaves
var LEAVE = BREATHE + 6 * 14;   // breath + calmer 6-step walk-out
setupComp(400, 500, WALK + WORK + LEAVE, "#1D1A39");

var rootPv = pivot("figure", null, 0, Y(380)), root = rootPv.inner;
shape(ellipsePath(0, Y(382), U(44), U(6.5)), "floor_shadow", "#130F2A", root);

// Whole body dips slightly at the knees when the flex lands.
var body = nul("body", root, 0, 0);

// Legs: one smooth outline each (no knee seams), shadow on the outer edge.
var LEGS = [];
[1, -1].forEach(function (sd) {
  var sideOuter = nul("leg_" + (sd > 0 ? "r" : "l"), body, 0, 0);
  api.set(sideOuter, { "scale.x": sd });
  var legPv = pivot("hip", sideOuter, X(10), Y(294)), side = legPv.inner;
  LEGS.push(legPv);
  // Tops start at y 302, well inside the shorts, so the smooth outline cannot bulge out past the hem.
  var inner = [[9, 378], [8.4, 368], [8, 356], [8.6, 346], [7.4, 336], [4.8, 322], [3.6, 311], [3.6, 302]];
  var outer = [[15, 302], [18.4, 310], [19.6, 321], [16.8, 336], [17.6, 347], [17.2, 360], [15.2, 371], [14.4, 378]];
  shape(smoothD(outer.concat(inner)), "leg_shadow", PAL.skin.s, side);
  shape(smoothD(outer.map(function (q) { return [q[0] - 2.6, q[1]]; }).concat(inner)), "leg", PAL.skin.b, side);
  softBall("shoe", side, X(13), Y(380), U(8), U(3.8), PAL.shoe);
});

// Shorts.
// Top edge sits under the shirt hem (shirt +-15.5 at y 287, shorts +-15.2 there), so the waist line is one clean edge.
var shortsOuter = [[-13.5, 280], [13.5, 280], [23, 320], [3.2, 318], [0, 308], [-3.2, 318], [-23, 320]];
shape(polyPath(D(shortsOuter)), "shorts_shadow", PAL.shorts.s, body);
shape(polyPath(D([[-13.5, 280], [11.2, 280], [20.2, 318.6], [3.2, 316.8], [0, 307], [-3.2, 316.8], [-23, 318.6]])), "shorts", PAL.shorts.b, body);

// Upper body bobs during curls and lifts for the flex.
var upper = nul("upper", body, 0, 0);
// Neck runs down behind the shirt and widens at the base (the slope into the shoulders), so the skin seen through
// the V-neck is the same shape as the neck, lit the same way (shadow on the end side). The shirt hides the rest.
// The widening curves inward (concave), like a real neck sloping into the shoulders.
shape(polyPath(D([[-5.5, 190], [5.5, 190], [5.5, 199.5], [6, 202.5], [7.3, 205], [9.5, 207], [9.5, 224], [-9.5, 224], [-9.5, 207], [-7.3, 205], [-6, 202.5], [-5.5, 199.5]])), "neck_shadow", PAL.skin.s, upper);
shape(polyPath(D([[-5.5, 190], [3, 190], [3, 199.5], [3.3, 202.5], [4.1, 205], [5.6, 207], [5.6, 224], [-9.5, 224], [-9.5, 207], [-7.3, 205], [-6, 202.5], [-5.5, 199.5]])), "neck", PAL.skin.b, upper);
shape(DPath().M(-5.5, 191).L(5.5, 191).L(5.5, 196.5).Q(0, 200.5, -5.5, 196.5).Z(), "chin_shadow", PAL.skin.s, upper);  // separates head from neck

var chest = nul("chest", upper, 0, Y(250));          // widens during the flex and breathes
// v: how far this layer's V-neck opening is pushed out. The base and rim layers open 1.4 wider than the shadow
// layer, so a thin darker band lines the V like a collar; no edge ever runs across the neck.
function torsoPath(insR, insL, insT, v) {
  var d = DPath();
  d.M(-7, 205 + insT).Q(-16.25 + insL, 206 + insT, -25 + insL, 214 + insT * 0.5)
   .C(-27 + insL, 231, -15 + insL * 0.5, 256, -15.5 + insL * 0.5, 287)   // straight, level hem
   .L(15.5 - insR, 287)
   .C(15 - insR, 256, 27 - insR, 231, 25 - insR, 214).Q(16.25 - insR * 0.5, 206 + insT, 7, 205 + insT)
   .Q(3.4, 214.5 + v, 0, 217 + v).Q(-3.4, 214.5 + v, -7, 205 + insT);   // V-neck scoop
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
  // Upper arm tapers to the elbow, bicep bulge on the inner side, tricep curve on the outer side.
  celLimb("upperarm", sh, 29, 8.4, 5.6, 1.4, 2.6, 0.32, 0.62, PAL.skin);
  // Shoulder cap: over the upper arm, under the bicep, so the outline reads shoulder mound, small dip, bicep peak.
  // Its one-sided shade is the crease where the shoulder ties into the arm. Own null so it can pump a little.
  var dl = nul("deltoid", sh, U(1.8), U(1));
  shape(ellipsePath(U(0.8), -U(0.6), U(8.6), U(6.8)), "deltoid_shadow", PAL.skin.s, dl);
  shape(ellipsePath(0, U(0.5), U(8.2), U(6.4)), "deltoid", PAL.skin.b, dl);
  // Bicep: a teardrop, not an oval. It rises gently after a small dip past the shoulder, peaks about
  // two-thirds along, then drops steeply into the elbow. Grows from the arm's centre line (scale.y), and its
  // shadow peeks out only at the elbow end, as the crease against the forearm.
  var BICEP = [[6.5, 0], [8.5, 2.6], [11.5, 4.5], [15, 5.2], [18.5, 4.9], [21.5, 3.4], [23.8, 1], [23.5, -1.6], [15, -2.8], [8, -1.6]];
  var bic = nul("bicep", sh, 0, U(0.2));
  shape(smoothPath(BICEP.map(function (q) { return [U(q[0] + 1.3), U(q[1] - 0.3)]; })), "bicep_shadow", PAL.skin.s, bic);
  shape(smoothPath(BICEP.map(function (q) { return [U(q[0]), U(q[1])]; })), "bicep", PAL.skin.b, bic);
  // Forearm starts narrower than the upper arm ends (no bump at the elbow), swells just below it, slims to the wrist.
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
  celRect("bar", wr, -U(1.6), U(1.6), -U(14), U(14), PAL.bar);
  [1, -1].forEach(function (m) { celRect("plate", wr, -U(8), U(8), U(12 * m - 2.8), U(12 * m + 2.8), PAL.plate); });
  softBall("fist", wr, 0, 0, U(5), U(5.3), PAL.skin);
  ARMS.push({ sh: sh, el: el, bic: bic, dl: dl, shine: shine });
});

// ---------- animation ----------
var POSE = {
  rest: { a1: 84,  a2: 93,   bic: 0.85 },   // relaxed: slight elbow bend, hand near the thigh
  curl: { a1: 80,  a2: -112, bic: 1.6,  bx: 1.02, dl: 1.03 },
  over: { a1: -16, a2: -100, bic: 2.5,  bx: 1.05, dl: 1.1 },    // overshoot: the peak pops up big
  flex: { a1: -12, a2: -95,  bic: 2.25, bx: 1.03, dl: 1.07 },
  pump: { a1: -12, a2: -95,  bic: 2.75, bx: 1.06, dl: 1.12 },
};
function keyArm(arm, f, p, lag) {           // lag: forearm trails the upper arm (overlapping action)
  keyR(arm.sh, f, -p.a1);
  keyR(arm.el, f + (lag || 0), -(p.a2 - p.a1));
  key(arm.bic, f, { "scale.y": p.bic, "scale.x": p.bx || 1 });
  key(arm.dl, f, { "scale.x": p.dl || 1, "scale.y": p.dl || 1 });
}
// Walk-in: 5 steps. The arm opposite the swinging leg comes forward (elbow bends, hand rises a little),
// the other swings back nearly straight; forearms trail by 2 frames.
var FWD = { a1: 81, a2: 106, bic: 0.95 }, BACK = { a1: 88, a2: 89, bic: 0.85 };
ARMS.forEach(function (a) { keyArm(a, 0, POSE.rest); });
var walkEnd = strideWalk({ root: rootPv, body: body, upper: upper, head: headPv.outer, legs: LEGS, legLen: 84,
  fromX: -290, steps: 5, stepLen: 13, lift: 6, bob: U(1.7), sway: U(0.9), tilt: 1.3, lean: 2,
  onStep: function (f0, i, half, sw) {
    keyArm(ARMS[1 - sw], f0 + half, FWD, 2);
    keyArm(ARMS[sw], f0 + half, BACK, 2);
  } });
ARMS.forEach(function (a) { keyArm(a, 5 * 13 + 5, POSE.rest, 2); });
if (walkEnd !== WALK) log("WARN walk length " + walkEnd + " != " + WALK);
T0 = WALK;   // everything below is the looping workout
ARMS.forEach(function (a) { keyArm(a, 0, POSE.rest); keyArm(a, 108, POSE.rest); });
var bob = [[0, 0]];
for (var rep = 0; rep < 4; rep++) {
  var f0 = rep * 27, arm = ARMS[rep % 2];
  keyArm(arm, f0, POSE.rest); keyArm(arm, f0 + 13, POSE.curl); keyArm(arm, f0 + 27, POSE.rest);
  bob.push([f0 + 13, U(1.2)], [f0 + 27, 0]);
}
ARMS.forEach(function (a) {
  keyArm(a, 122, POSE.over); keyArm(a, 127, POSE.flex);
  keyArm(a, 133, POSE.pump); keyArm(a, 140, POSE.flex); keyArm(a, 147, POSE.pump); keyArm(a, 154, POSE.flex);
  keyArm(a, 165, POSE.flex); keyArm(a, 183, POSE.rest);
  a.shine.forEach(function (s, i) {
    // Burst out from the bicep and pull back in (scale, not opacity, so it survives the Lottie export).
    var burst = [[0, 0], [124 + i, 0], [127 + i, 1], [162, 1], [166, 0]];
    keys(s, "scale.x", burst); keys(s, "scale.y", burst);
  });
});
bob.push([108, 0], [122, U(3.4)], [127, U(3)], [165, U(3)], [183, 0]);
keys(upper, "position.y", bob);
keys(body, "position.y", [[118, 0], [123, -U(1.2)], [129, 0], [185, 0]]);   // little knee dip on the lift
keys(chest, "scale.x", [[0, 1], [108, 1], [127, 1.05], [165, 1.05], [183, 1]]);
keys(chest, "scale.y", [[0, 1], [27, 1.012], [54, 1], [81, 1.012], [108, 1], [127, 1.02], [165, 1.02], [185, 1]]);
keysR(headPv.outer, [[0, 0], [122, 0], [128, -2.5], [160, -2.5], [175, 0]]);

// Breath: chest rises and falls once, then he strolls off through the end side (speed ramps up from standing).
T0 = WALK + WORK;
keys(chest, "scale.y", [[0, 1], [7, 1.03], [BREATHE, 1]]);
T0 = WALK + WORK + BREATHE;
ARMS.forEach(function (a) { keyArm(a, 0, POSE.rest); });
strideWalk({ root: rootPv, body: body, upper: upper, head: headPv.outer, legs: LEGS, legLen: 84,
  fromX: 0, toX: 300, depart: true, steps: 6, stepLen: 14, lift: 6, bob: U(1.7), sway: U(0.9), tilt: 1.3, lean: 2,
  onStep: function (f0, i, half, sw) {
    keyArm(ARMS[1 - sw], f0 + half, FWD, 2);
    keyArm(ARMS[sw], f0 + half, BACK, 2);
  } });

T0 = 0;
var END = WALK + WORK + LEAVE;
previews("human", [0, 12, 30, WALK, WALK + 13, WALK + 40, WALK + 125, WALK + 140, END - 70, END - 45, END - 20, END]);
var gifFrames = []; for (var g = 0; g < END; g += 3) gifFrames.push(g);
previews("hgif", gifFrames, 50);
previews("neckhi", [WALK, 30, WALK + 140], 300);   // 3x close-ups of the neck: standing, walking, flexing

exportLottie("human");
finish("human");
