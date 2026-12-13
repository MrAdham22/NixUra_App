// Chonk: an original chunky bean creature. Waddles in from the start side, hops into a proud double-biceps flex.
// 400x500, 30 fps. Frames 0..WALK = walk-in (play once); WALK..end = flex (loops seamlessly).
CFG.S = 2; CFG.YC = 250;
var PAL = {
  body:  { b: "#F39F5A", s: "#D9772B" },
  foot:  { b: "#F39F5A", s: "#B9601E" },
  stalk: { b: "#D9772B", s: "#B9601E" },
  orb:   { b: "#AE445A", s: "#862549" },
  arm:   { b: "#F39F5A", s: "#D9772B", o: "#A8541A", ow: 1.1 },
};
var BELLY = "#FBD0A8", EYE = "#FFF4EA", PUPIL = "#1D1A39", MOUTH = "#862549", TONGUE = "#AE445A", STAR = "#FBD0A8";
var WALK = 58, LOOP = 112;
setupComp(400, 500, WALK + LOOP - 1, "#1D1A39");

var rootPv = pivot("creature", null, 0, Y(340)), root = rootPv.inner;
shape(ellipsePath(0, Y(342), U(46), U(6)), "floor_shadow", "#130F2A", root);
var body = nul("body", root, 0, 0);

// Feet (behind the body), each on a hip pivot for the waddle steps.
var LEGS = [];
[1, -1].forEach(function (sd) {
  var side = nul("foot_side", body, 0, 0);
  api.set(side, { "scale.x": sd });
  var pv = pivot("hip", side, X(17), Y(330));
  softBall("foot", pv.inner, X(18), Y(337), U(12), U(6.5), PAL.foot);
  LEGS.push(pv);
});

var hop = nul("hop", body, 0, 0);
var sqPv = pivot("squash", hop, 0, Y(338)), C = sqPv.inner;

// Antennae (behind the body).
var ANT = [];
[1, -1].forEach(function (sd) {
  var side = nul("ant_side", C, 0, 0);
  api.set(side, { "scale.x": sd });
  var pv = pivot("antenna", side, X(10), Y(232));
  var stalk = nul("stalk", pv.inner, X(10), Y(232));
  api.set(stalk, R(Math.atan2(32, 10) * 180 / Math.PI));
  celLimb("stalk", stalk, 33.5, 2.6, 2.1, 0.4, 0.4, 0.3, 0.7, PAL.stalk, 1.1);
  softBall("orb", pv.inner, X(20), Y(198), U(6.5), U(6.5), PAL.orb);
  ANT.push(pv);
});

// Body: one bean shape, shadow crescent on the end side and bottom.
var bodyPts = mirrorPts([[0, 222], [22, 226], [34, 242], [40, 268], [44, 298], [42, 320], [32, 334], [0, 338]]);
shape(smoothD(bodyPts), "body_shadow", PAL.body.s, C);
shape(smoothD(scaleAbout(bodyPts, -20, 236, 0.9, 0.94)), "body", PAL.body.b, C);
shape(ellipsePath(X(-1), Y(306), U(25), U(21)), "belly", BELLY, C);

// Face.
var EYES = [], ARCS = [];
[1, -1].forEach(function (sd) {
  var pv = pivot("eye", C, X(13 * sd), Y(254));
  var ids = [
    shape(ellipsePath(X(13 * sd), Y(254), U(8.5), U(10)), "eye_white", EYE, pv.inner),
    shape(ellipsePath(X(11.5 * sd), Y(256.5), U(4.6), U(5.6)), "pupil", PUPIL, pv.inner),
    shape(ellipsePath(X(11.5 * sd - 1.6), Y(254.3), U(1.6), U(1.6)), "eye_shine", EYE, pv.inner),
  ];
  var arc = shape(smoothD([[13 * sd - 8, 257], [13 * sd - 4, 251], [13 * sd, 249.4], [13 * sd + 4, 251], [13 * sd + 8, 257],
    [13 * sd + 6, 258.4], [13 * sd, 252.6], [13 * sd - 6, 258.4]], 0.6), "happy_eye", PUPIL, C);
  api.set(arc, { "opacity": 0 });
  EYES.push({ pv: pv, ids: ids }); ARCS.push(arc);
  var blush = shape(ellipsePath(X(24 * sd), Y(266), U(5.5), U(3.2)), "blush", "#AE445A", C);
  api.set(blush, { "opacity": 55 });
});
var mouthPv = pivot("mouth", C, 0, Y(270));
shape(DPath().M(-6, 268).C(-6, 277, 6, 277, 6, 268).Z(), "mouth", MOUTH, mouthPv.inner);
shape(ellipsePath(0, Y(272.6), U(3), U(1.7)), "tongue", TONGUE, mouthPv.inner);

// Arms in front: right, then mirrored left.
var ARMS = [];
[1, -1].forEach(function (sd) {
  var side = nul("arm_side", C, 0, 0);
  api.set(side, { "scale.x": sd });
  var sh = nul("shoulder", side, X(37), Y(280));
  celLimb("upperarm", sh, 21, 9.6, 7.6, 1.8, 1.8, 0.35, 0.62, PAL.arm);
  var bic = nul("bicep", sh, U(10.5), U(2.8));
  shape(ellipsePath(0, U(2), U(9.2), U(4.5)), "bicep_outline", PAL.arm.o, bic);
  shape(ellipsePath(0, U(2), U(8.4), U(3.7)), "bicep_shadow", PAL.arm.s, bic);
  shape(ellipsePath(-U(0.6), U(2.5), U(7.2), U(3)), "bicep", PAL.arm.b, bic);
  softBall("deltoid", sh, U(1), U(0.4), U(8.6), U(8.2), PAL.arm);
  var el = nul("elbow", sh, U(21), 0);
  celLimb("forearm", el, 18, 8, 6.4, 2.4, 0.8, 0.25, 0.5, PAL.arm);
  softBall("fist", el, U(19), 0, U(7.6), U(7.6), PAL.arm);
  ARMS.push({ sh: sh, el: el, bic: bic });
});

// Sparkles (outside the squash so they stay crisp).
var STARS = [];
[[-60, 226, 6], [62, 222, 6.5], [-68, 282, 4.5], [70, 276, 4.5]].forEach(function (s, i) {
  var n = nul("star" + i, root, X(s[0]), Y(s[1]));
  shape(starPath(U(s[2])), "star", STAR, n);
  api.set(n, { "scale.x": 0, "scale.y": 0 });
  STARS.push(n);
});

// ---------- animation ----------
var POSE = {
  rest: { a1: 62, a2: 80, bic: 0.85 },
  wind: { a1: 74, a2: 96, bic: 0.85 },
  over: { a1: -16, a2: -104, bic: 1.55 },
  flex: { a1: -8, a2: -100, bic: 1.45 },
};
function keyArm(arm, f, p, bic) {
  keyR(arm.sh, f, -p.a1);
  keyR(arm.el, f, -(p.a2 - p.a1));
  key(arm.bic, f, { "scale.y": bic === undefined ? p.bic : bic });
}
function keyBoth(f, p, bic) { ARMS.forEach(function (a) { keyArm(a, f, p, bic); }); }
function squash(f, sx, sy) { key(sqPv.outer, f, { "scale.x": sx, "scale.y": sy }); }
function eyesOpen(f, open) {
  EYES.forEach(function (e) { e.ids.forEach(function (id) { key(id, f, { "opacity": open ? 100 : 0 }); }); });
  ARCS.forEach(function (a) { key(a, f, { "opacity": open ? 0 : 100 }); });
}
function antennae(list) { ANT.forEach(function (a) { keysR(a.outer, list); }); }

// Walk-in: waddle with arm swing and springy antennae.
walkIn({ root: rootPv, body: body, body2: sqPv.outer, legs: LEGS, fromX: -300, steps: 4, stepLen: 12,
  lift: U(5), bob: U(2.4), lean: 2, waddle: 5,
  onStep: function (f0, i, half) {
    var sw = (i % 2 ? 1 : -1) * 10;
    keyArm(ARMS[0], f0 + half, { a1: 62 + sw, a2: 80 + sw, bic: 0.85 });
    keyArm(ARMS[1], f0 + half, { a1: 62 - sw, a2: 80 - sw, bic: 0.85 });
    antennae([[f0 + half + 3, (i % 2 ? 1 : -1) * 9]]);
  } });
keyBoth(0, POSE.rest); keyBoth(52, POSE.rest);
antennae([[0, 0], [52, -6], [57, 0]]);
eyesOpen(0, true);
squash(0, 1, 1);

T0 = WALK;   // looping flex
keyBoth(0, POSE.rest); squash(0, 1, 1); keys(hop, "position.y", [[0, 0]]);
// anticipation -> hop -> land -> settle
keyBoth(10, POSE.wind); squash(10, 1.1, 0.88);
keyBoth(18, POSE.over); squash(18, 0.92, 1.1); keys(hop, "position.y", [[10, 0], [18, U(14)], [24, 0]]);
squash(24, 1.12, 0.86); squash(30, 0.98, 1.03); squash(34, 1, 1);
keyBoth(30, POSE.flex);
// two-beat pumps while holding the flex
[[40, 1.8], [46, 1.45], [52, 1.85], [58, 1.45], [64, 1.95], [72, 1.5]].forEach(function (fb) { keyBoth(fb[0], POSE.flex, fb[1]); });
[[40, 1.02, 0.99], [46, 1, 1], [52, 1.02, 0.99], [58, 1, 1], [64, 1.03, 0.985], [72, 1, 1]].forEach(function (s) { squash(s[0], s[1], s[2]); });
eyesOpen(20, true); eyesOpen(23, false); eyesOpen(80, false); eyesOpen(83, true);
keys(mouthPv.outer, "scale.x", [[0, 1], [20, 1], [24, 1.35], [80, 1.35], [86, 1]]);
keys(mouthPv.outer, "scale.y", [[0, 1], [20, 1], [24, 1.2], [80, 1.2], [86, 1]]);
antennae([[0, 0], [12, 6], [18, -18], [24, 14], [30, -8], [36, 4], [42, 0], [86, 0], [90, -7], [96, 4], [102, 0]]);
// relax, settle bounce, idle breath and a blink back to the loop start
keyBoth(78, POSE.flex, 1.45); keyBoth(94, POSE.rest);
squash(86, 1, 1); squash(92, 1.05, 0.95); squash(98, 1, 1); squash(106, 1.015, 0.99); squash(111, 1, 1);
EYES.forEach(function (e) { keys(e.pv.outer, "scale.y", [[0, 1], [100, 1], [103, 0.1], [106, 1]]); });
keyBoth(LOOP - 1, POSE.rest);
STARS.forEach(function (n, i) {
  var a = 26 + i * 3;
  keys(n, "scale.x", [[0, 0], [a, 0], [a + 6, 1.15], [a + 12, 0.7], [a + 20, 1], [a + 30, 0.6], [76, 0.9], [82, 0]]);
  keys(n, "scale.y", [[0, 0], [a, 0], [a + 6, 1.15], [a + 12, 0.7], [a + 20, 1], [a + 30, 0.6], [76, 0.9], [82, 0]]);
  keysR(n, [[a, 0], [82, i % 2 ? 45 : -45]]);
});
T0 = 0;

previews("creature", [0, 18, 36, WALK, WALK + 10, WALK + 18, WALK + 40, WALK + 64, WALK + 100]);
var gf = []; for (var g = 0; g < WALK + LOOP; g += 3) gf.push(g);
previews("cgif", gf, 50);
exportLottie("creature");
finish("creature");
