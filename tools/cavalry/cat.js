// Gym tabby: an original muscular cat with a sweatband. Walks in, 3 one-arm curls, then a double-biceps flex.
// 400x500, 30 fps. Frames 0..WALK = walk-in (play once); WALK..end = workout (loops seamlessly).
CFG.S = 1.8; CFG.YC = 252;
var PAL = {
  fur:   { b: "#862549", s: "#5E1838", r: "#A8405E", o: "#3E0F25", ow: 1.1 },
  light: { b: "#E8BCB9", s: "#C2918F" },
  band:  { b: "#F39F5A", s: "#D9772B" },
  plate: { b: "#451952", s: "#2E1238" },
  bar:   { b: "#E8BCB9", s: "#9C7F92" },
};
var STRIPE = "#5E1838", BROW = "#3E0F25", SCLERA = "#FBD0A8", IRIS = "#F39F5A", PUPIL = "#1D1A39", NOSE = "#AE445A";
var WALK = 66, LOOP = 150;
setupComp(400, 500, WALK + LOOP - 1, "#1D1A39");

var rootPv = pivot("cat", null, 0, Y(368)), root = rootPv.inner;
shape(ellipsePath(0, Y(370), U(56), U(7)), "floor_shadow", "#130F2A", root);
var body = nul("body", root, 0, 0);

// Tail (behind everything), striped, wagging from the hip.
var tailPv = pivot("tail", body, X(18), Y(318));
var tailC = [[18, 318], [36, 316], [52, 302], [60, 282], [58, 262], [50, 248]];
shape(smoothD(ribbonD(tailC, 9, 4.5), 0.8), "tail", PAL.fur.b, tailPv.inner);
[[44, 312], [56, 292], [60, 272]].forEach(function (q, i) {
  shape(ellipsePath(X(q[0]), Y(q[1]), U(4.2), U(1.6)), "tail_stripe" + i, STRIPE, tailPv.inner);
});
softBall("tail_tip", tailPv.inner, X(50), Y(248), U(3.4), U(3.4), PAL.light);

// Legs: short and thick, one smooth outline each, big feet.
var LEGS = [];
[1, -1].forEach(function (sd) {
  var side = nul("leg_side", body, 0, 0);
  api.set(side, { "scale.x": sd });
  var pv = pivot("hip", side, X(13), Y(326));
  var outer = [[25, 320], [29, 334], [27, 349], [23, 361]], inner = [[8, 361], [6, 348], [4.5, 334], [3, 320]];
  shape(smoothD(outer.concat(inner)), "leg_shadow", PAL.fur.s, pv.inner);
  shape(smoothD(outer.map(function (q) { return [q[0] - 3, q[1]]; }).concat(inner)), "leg", PAL.fur.b, pv.inner);
  softBall("foot", pv.inner, X(18), Y(364), U(15), U(7), PAL.light);
  shape(ellipsePath(X(13), Y(366.5), U(0.7), U(3)), "toe_a", PAL.light.s, pv.inner);
  shape(ellipsePath(X(21), Y(366.5), U(0.7), U(3)), "toe_b", PAL.light.s, pv.inner);
  LEGS.push(pv);
});

// Upper body: torso, chest definition, head; bobs and breathes.
var upper = nul("upper", body, 0, 0);
var chestPv = pivot("chest", upper, 0, Y(300)), CH = chestPv.inner;
var torso = mirrorPts([[0, 204], [14, 206], [30, 214], [47, 226], [50, 240], [45, 258], [35, 280], [24, 298], [23, 312], [25, 326], [12, 334], [0, 331]]);
shape(smoothD(torso), "torso_shadow", PAL.fur.s, CH);
shape(smoothD(scaleAbout(torso, -16, 262, 0.93, 0.975)), "torso", PAL.fur.b, CH);
[1, -1].forEach(function (sd) {
  shape(ellipsePath(X(16 * sd), Y(239.5), U(17), U(11)), "pec_shadow", PAL.fur.s, CH);
  shape(ellipsePath(X(15.4 * sd), Y(236.6), U(16), U(9.6)), "pec", PAL.fur.r, CH);
  [258, 272, 286].forEach(function (y, i) {
    shape(ellipsePath(X(7.2 * sd), Y(y), U(5.8 - i * 0.4), U(5.2)), "ab" + i, PAL.fur.r, CH);
  });
});
shape(polyPath(D([[-0.7, 249], [0.7, 249], [0.7, 292], [-0.7, 292]])), "ab_line", PAL.fur.s, CH);

// Head on a neck pivot.
var headPv = pivot("head", upper, 0, Y(206)), HD = headPv.inner;
[1, -1].forEach(function (sd) {
  var side = nul("ear_side", HD, 0, 0);
  api.set(side, { "scale.x": sd });
  shape(smoothD([[11, 166], [25, 132], [36, 170]], 0.35), "ear", PAL.fur.s, side);
  shape(smoothD([[16, 164], [25, 141], [31, 166]], 0.35), "ear_inner", PAL.light.b, side);
});
var headPts = mirrorPts([[0, 150], [16, 152], [28, 160], [34, 174], [36, 187], [41, 196], [34, 199], [35, 206], [24, 212], [12, 216], [0, 217]]);
shape(smoothD(headPts), "head_shadow", PAL.fur.s, HD);
shape(smoothD(scaleAbout(headPts, -12, 176, 0.94, 0.97)), "head", PAL.fur.b, HD);
[[0, 155, 5.5], [-7, 156.5, 4.6], [7, 156.5, 4.6]].forEach(function (q, i) {
  shape(ellipsePath(X(q[0]), Y(q[1]), U(1.5), U(q[2])), "forehead_stripe" + i, STRIPE, HD);
});
// Sweatband with knot tails on the start side.
shape(polyPath(D([[-34, 161], [34, 161], [35.5, 169], [-35.5, 169]])), "band_shadow", PAL.band.s, HD);
shape(polyPath(D([[-34, 161], [33, 161], [34, 167], [-35.5, 167]])), "band", PAL.band.b, HD);
var knotPv = pivot("knot", HD, X(-34), Y(165));
shape(smoothD([[-34, 163], [-46, 158], [-48, 164], [-35, 167]], 0.5), "knot_a", PAL.band.s, knotPv.inner);
shape(smoothD([[-34, 165], [-44, 172], [-40, 176], [-33, 168]], 0.5), "knot_b", PAL.band.b, knotPv.inner);
// Eyes with angry lids and brows.
var EYE_PV = [], BROWS = [];
[1, -1].forEach(function (sd) {
  var pv = pivot("eye", HD, X(12 * sd), Y(181));
  shape(ellipsePath(X(12 * sd), Y(181), U(8), U(7)), "sclera", SCLERA, pv.inner);
  shape(ellipsePath(X(11 * sd), Y(182), U(5), U(5)), "iris", IRIS, pv.inner);
  shape(ellipsePath(X(11 * sd), Y(182), U(1.6), U(4)), "pupil", PUPIL, pv.inner);
  shape(ellipsePath(X(11 * sd - 1.7), Y(180), U(1.2), U(1.2)), "eye_shine", "#FFFFFF", pv.inner);
  EYE_PV.push(pv);
  var side = nul("lid_side", HD, 0, 0);
  api.set(side, { "scale.x": sd });
  shape(polyPath(D([[2, 171], [22, 171], [22, 175.6], [3, 180.4]])), "lid", PAL.fur.b, side);
  var brow = nul("brow", side, 0, 0);
  shape(polyPath(D([[1.5, 178.6], [23.4, 171.4], [24, 174.4], [2.6, 181.4]])), "brow", BROW, brow);
  BROWS.push(brow);
});
// Muzzle, nose, gritted mouth, whiskers.
[1, -1].forEach(function (sd) { softBall("muzzle", HD, X(6.6 * sd), Y(197), U(8), U(6.4), PAL.light, U(1)); });
softBall("chin", HD, 0, Y(204.5), U(6), U(3.8), PAL.light, U(0.8));
shape(smoothD([[-4.2, 189], [4.2, 189], [0, 194.6]], 0.45), "nose", NOSE, HD);
shape(smoothD([[-5.5, 202.6], [0, 201.2], [5.5, 202.6], [5.5, 203.8], [0, 202.6], [-5.5, 203.8]], 0.4), "mouth", BROW, HD);
[1, -1].forEach(function (sd) {
  [[196, 191.5], [198.5, 199], [201, 206]].forEach(function (w, i) {
    var id = shape(polyPath(D([[13 * sd, w[0] - 0.35], [31 * sd, w[1] - 0.35], [31 * sd, w[1] + 0.35], [13 * sd, w[0] + 0.35]])), "whisker" + i, PAL.light.b, HD);
    api.set(id, { "opacity": 70 });
  });
});
// Sweat drop (hidden until the last rep).
var sweatN = nul("sweat", HD, X(27), Y(158));
shape(smoothL([[0, -4], [2.6, 1.4], [0, 3.4], [-2.6, 1.4]], 0.7), "sweat", "#BFE3F2", sweatN);
api.set(sweatN, { "opacity": 0 });

// Arms in front: [0] = start side (curls), [1] = end side (holds).
var ARMS = [];
[-1, 1].forEach(function (sd) {
  var side = nul("arm_side", upper, 0, 0);
  api.set(side, { "scale.x": sd });
  var sh = nul("shoulder", side, X(46), Y(228));
  celLimb("upperarm", sh, 34, 12, 9.5, 3, 3, 0.35, 0.62, PAL.fur);
  [12, 21].forEach(function (x, i) {
    shape(polyPath([[U(x), -U(7)], [U(x + 2.2), -U(7)], [U(x + 2.2), U(7)], [U(x), U(7)]]), "arm_stripe" + i, STRIPE, sh);
  });
  var bic = nul("bicep", sh, U(17), U(4.2));
  shape(ellipsePath(0, U(2.4), U(12.4), U(5.6)), "bicep_outline", PAL.fur.o, bic);
  shape(ellipsePath(0, U(2.4), U(11.4), U(4.6)), "bicep_shadow", PAL.fur.s, bic);
  shape(ellipsePath(-U(0.8), U(3), U(10), U(3.8)), "bicep", PAL.fur.r, bic);
  softBall("deltoid", sh, U(1), U(1), U(14), U(12.5), PAL.fur);
  var shine = [];
  [60, 90, 120].forEach(function (deg, i) {
    var holder = nul("shine" + i, sh, U(17), U(16));
    api.set(holder, R(deg));
    var line = shape(polyPath([[U(8), -U(1)], [U(16), -U(1)], [U(16), U(1)], [U(8), U(1)]]), "shine" + i, "#FBD0A8", holder);
    api.set(line, { "opacity": 0 });
    shine.push(line);
  });
  var el = nul("elbow", sh, U(34), 0);
  celLimb("forearm", el, 30, 10.5, 7.6, 3.4, 1.2, 0.2, 0.5, PAL.fur);
  shape(polyPath([[U(23), -U(8.2)], [U(28), -U(8.2)], [U(28), U(8.2)], [U(23), U(8.2)]]), "wristband", PAL.band.b, el);
  var wr = nul("wrist", el, U(31), 0);
  celRect("bar", wr, -U(2), U(2), -U(17), U(17), PAL.bar);
  [1, -1].forEach(function (m) { celRect("plate", wr, -U(10), U(10), U(15 * m - 3.4), U(15 * m + 3.4), PAL.plate); });
  softBall("paw", wr, 0, 0, U(8.6), U(8.6), PAL.light);
  ARMS.push({ sh: sh, el: el, bic: bic, shine: shine });
});

// ---------- animation ----------
var POSE = {
  hang: { a1: 82, a2: 88, bic: 0.9 },
  curl: { a1: 74, a2: -112, bic: 1.35 },
  over: { a1: -20, a2: -104, bic: 1.55 },
  flex: { a1: -14, a2: -100, bic: 1.45 },
};
function keyArm(arm, f, p, bic) {
  keyR(arm.sh, f, -p.a1);
  keyR(arm.el, f, -(p.a2 - p.a1));
  key(arm.bic, f, { "scale.y": bic === undefined ? p.bic : bic });
}
function swing(d) { return { a1: 82 + d, a2: 86 + d, bic: 0.9 }; }

// Walk-in: heavy, confident steps.
walkIn({ root: rootPv, body: body, legs: LEGS, fromX: -320, steps: 4, stepLen: 14, lift: U(5), bob: U(2.2), lean: 2,
  onStep: function (f0, i, half) {
    var d = (i % 2 ? 1 : -1) * 8;
    keyArm(ARMS[0], f0 + half, swing(d)); keyArm(ARMS[1], f0 + half, swing(-d));
  } });
ARMS.forEach(function (a) { keyArm(a, 0, POSE.hang); keyArm(a, 60, POSE.hang); });
keysR(tailPv.outer, [[0, 0], [14, 8], [28, -6], [42, 8], [56, -4], [66, 0]]);
keysR(knotPv.outer, [[0, 0], [14, -10], [28, 6], [42, -10], [56, 4], [66, 0]]);

T0 = WALK;   // looping workout
ARMS.forEach(function (a) { keyArm(a, 0, POSE.hang); });
var nod = [[0, 0]], squint = [[0, 1]];
for (var r = 0; r < 3; r++) {
  var f0 = r * 26, c = ARMS[0];
  keyArm(c, f0, POSE.hang); keyArm(c, f0 + 11, POSE.curl);
  keyArm(c, f0 + 13, { a1: 73, a2: -114, bic: 1.42 }); keyArm(c, f0 + 15, { a1: 75, a2: -111, bic: 1.38 });
  keyArm(c, f0 + 26, POSE.hang);
  keyArm(ARMS[1], f0 + 13, { a1: 83, a2: 89, bic: 0.92 }); keyArm(ARMS[1], f0 + 26, POSE.hang);
  nod.push([f0 + 11, 2], [f0 + 24, 0]);
  squint.push([f0 + 9, 1], [f0 + 12, 0.72], [f0 + 16, 0.72], [f0 + 22, 1]);
}
keys(sweatN, "opacity", [[0, 0], [62, 0], [64, 100], [76, 100], [82, 0]]);
keys(sweatN, "position.y", [[62, Y(158)], [82, Y(192)]]);
keyArm(ARMS[0], 78, POSE.hang); keyArm(ARMS[1], 78, POSE.hang);
ARMS.forEach(function (a) {
  keyArm(a, 88, POSE.over); keyArm(a, 93, POSE.flex);
  keyArm(a, 101, POSE.flex, 1.75); keyArm(a, 109, POSE.flex); keyArm(a, 117, POSE.flex, 1.8); keyArm(a, 125, POSE.flex);
  keyArm(a, 128, POSE.flex); keyArm(a, 142, POSE.hang); keyArm(a, LOOP - 1, POSE.hang);
  a.shine.forEach(function (s, i) { keys(s, "opacity", [[0, 0], [90 + i, 0], [93 + i, 100], [124, 100], [128, 0]]); });
});
squint.push([95, 1], [101, 0.8], [109, 1], [117, 0.8], [125, 1]);
EYE_PV.forEach(function (e) { keys(e.outer, "scale.y", squint); });
BROWS.forEach(function (b) { keys(b, "position.y", [[0, 0], [99, 0], [101, -U(1.2)], [109, 0], [115, 0], [117, -U(1.2)], [125, 0]]); });
nod.push([86, 0], [92, -3], [128, -3], [140, 0]);
keysR(headPv.outer, nod);
keys(upper, "position.y", [[0, 0], [78, 0], [88, U(3)], [93, U(2.4)], [128, U(2.4)], [142, 0]]);
keys(chestPv.outer, "scale.x", [[0, 1], [78, 1], [93, 1.05], [128, 1.05], [142, 1]]);
keys(chestPv.outer, "scale.y", [[0, 1], [13, 1.015], [26, 1], [39, 1.015], [52, 1], [65, 1.015], [78, 1], [93, 1.02], [128, 1.02], [LOOP - 1, 1]]);
keys(body, "position.y", [[0, 0], [86, 0], [90, -U(1.4)], [95, 0], [LOOP - 1, 0]]);
var wag = []; for (var w = 0; w < LOOP; w += 25) wag.push([w, (w / 25) % 2 ? 7 : -5]); wag.push([LOOP - 1, 0]);
keysR(tailPv.outer, [[0, 0]].concat(wag.slice(1)));
keysR(knotPv.outer, [[0, 0], [11, -6], [24, 3], [37, -6], [50, 3], [63, -6], [76, 0], [90, -12], [100, 4], [112, -4], [124, 0]]);
T0 = 0;

previews("cat", [0, 20, 42, WALK, WALK + 11, WALK + 63, WALK + 93, WALK + 117]);
var gf = []; for (var g = 0; g < WALK + LOOP; g += 3) gf.push(g);
previews("tgif", gf, 50);
exportLottie("cat");
finish("cat");
