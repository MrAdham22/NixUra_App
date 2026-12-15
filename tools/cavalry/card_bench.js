// Workout card scene 4, "bench press": a bench drops in behind him, he turns side-on, sits, lies back and presses the
// bar three times (the third rep sticks halfway and he grinds it out), racks it with a clank, sits up, turns back and
// the bench lifts away before he walks off. 720x360, 30 fps, first and last frames empty.
// The props only appear and leave while he is standing at the centre (frames 40..252): the app widens the walk-in and
// walk-off on wide cards by shifting the whole drawing, which must not drag the bench along.
eval(api.readFromFile(NX_ROOT + "human_rig.js"));
var WALK_OFF = 252, END = WALK_OFF + 44;
cardSetup(END);
var PAL = HUMAN_PAL;
var PLATE = { b: "#862549", s: "#5C1838" }, PAD = { b: "#3A2F6B", s: "#1D1A39" }, METAL = HUMAN_PAL.bar;

// ---------- side-view figure (design units; faces +x) ----------
// Torso: u runs from the hip (0) to the shoulder (76) and the neck (82); v points out of the chest.
var SHOULDER_U = 76, ARM1 = 29, ARM2 = 25, THIGH = 40, SHIN = 38;
var FAR = [-3, -2.5];                       // far arm and leg: a little behind, darker
function TL(pts) { return pts.map(function (q) { return [U(q[0]), -U(q[1])]; }); }   // torso (u, v) -> null-local
function dark(pal) { return { b: pal.s, s: pal.s }; }
function sideArm(name, parent, pal) {
  var sh = nul(name + "_sh", parent, 0, 0);
  celLimb("upperarm", sh, ARM1, 8.2, 5.6, 1.4, 2.4, 0.32, 0.62, pal);
  var el = nul(name + "_el", sh, U(ARM1), 0);
  celLimb("forearm", el, ARM2, 5, 3.6, 2.2, 1, 0.24, 0.5, pal);
  var wr = nul(name + "_wr", el, U(ARM2), 0);
  softBall("fist", wr, 0, 0, U(5), U(5.3), pal);
  return { sh: sh, el: el, wr: wr };
}
function sideLeg(name, parent, skin, shorts, shoe) {
  var th = nul(name + "_th", parent, 0, 0);
  celLimb("thigh", th, THIGH, 7.2, 5.2, 0.8, 0.4, 0.4, 0.7, skin);
  shape(polyPath([[-U(8), -U(9.5)], [U(17), -U(9)], [U(18), U(8.5)], [-U(8), U(9.5)]]), "shorts_leg", shorts.b, th);
  var kn = nul(name + "_kn", th, U(THIGH), 0);
  celLimb("shin", kn, SHIN, 5.2, 3, 0.9, 0.6, 0.25, 0.55, skin);
  var an = nul(name + "_an", kn, U(SHIN), 0);
  softBall("shoe", an, U(5), -U(2.2), U(10), U(4), shoe);
  return { th: th, kn: kn, an: an };
}

var side = nul("side", null, 0, 0);          // scale.x squashes him for the turn (pivot x 0 = his hip)
api.set(side, { "scale.x": 0 });
var farLeg = sideLeg("far_leg", side, dark(PAL.skin), dark(PAL.shorts), dark(PAL.shoe));
var farArm = sideArm("far_arm", side, dark(PAL.skin));

// ---------- the bench (drops in, lifts away); its front parts are drawn over him ----------
function benchPivot(name) { return pivot(name, null, 0, Y(382)); }
var bench = benchPivot("bench"), B = bench.inner;
shape(ellipsePath(X(-57), Y(382), U(92), U(5.5)), "bench_shadow", "#130F2A", B);
celRect("rack_upright", B, X(-98.5), X(-93.5), Y(382), Y(258), METAL);
celRect("rack_hook", B, X(-96), X(-80), Y(277), Y(274), METAL);
celRect("rack_lip", B, X(-81), X(-78), Y(277), Y(267), METAL);
celRect("post_head", B, X(-114), X(-109), Y(380), Y(343), METAL);
celRect("post_foot", B, X(-8), X(-3), Y(380), Y(343), METAL);
celRect("foot_head", B, X(-124), X(-99), Y(382), Y(378.5), METAL);
celRect("foot_foot", B, X(-18), X(7), Y(382), Y(378.5), METAL);
shape(smoothD([[-128, 340], [-126, 335], [12, 335], [14, 340], [12, 345], [-126, 345]], 0.3), "pad_shadow", PAD.s, B);
shape(smoothD([[-128, 339], [-126, 335], [12, 335], [14, 338], [12, 342], [-126, 342]], 0.3), "pad", PAD.b, B);

var tor = nul("side_torso", side, 0, 0);
shape(polyPath(TL([[80, -5], [97, -5], [97, 5], [80, 5]])), "neck", PAL.skin.s, tor);
var SHIRT = [[12, -14], [30, -15], [50, -15], [66, -13.5], [76, -9.5], [82, -5], [83, 0], [82, 5.5], [77, 12], [62, 16.5], [44, 15.5], [28, 14], [12, 14]];
shape(smoothPath(TL(SHIRT), 0.4), "shirt_shadow", PAL.top.s, tor);
shape(smoothPath(TL(SHIRT.map(function (q) { return [q[0], q[1] < 0 ? q[1] + 2.4 : q[1]]; })), 0.4), "shirt", PAL.top.b, tor);
var SHORTS = [[-6, -15.5], [16, -15.2], [16, 14.5], [-6, 14.2], [-11, 7], [-11, -8.5]];
shape(smoothPath(TL(SHORTS), 0.3), "shorts_shadow", PAL.shorts.s, tor);
shape(smoothPath(TL(SHORTS.map(function (q) { return [q[0], q[1] < 0 ? q[1] + 2.2 : q[1]]; })), 0.3), "shorts", PAL.shorts.b, tor);
// Head: pivots at the neck; hair on the back and top, a small nose shows which way he faces.
var headN = nul("side_head", tor, U(90), 0);
var HC = [14, -1.5];
function HL(pts) { return TL(pts.map(function (q) { return [q[0] + HC[0], q[1] + HC[1]]; })); }
softBall("nose", headN, HL([[-1, 11.4]])[0][0], HL([[-1, 11.4]])[0][1], U(2.6), U(2.4), PAL.skin);
softBall("head", headN, U(HC[0]), -U(HC[1]), U(11.8), U(11.8), PAL.skin);
(function hair() {
  var pts = [];
  for (var a = -128; a <= 36; a += 8) pts.push([12.8 * Math.cos(a * Math.PI / 180), 12.8 * Math.sin(a * Math.PI / 180)]);
  pts.push([7.5, 4], [6, -3], [1, -9], [-7, -10.5]);
  shape(smoothPath(HL(pts), 0.3), "hair", PAL.hair.b, headN);
})();
shape(ellipsePath(HL([[-1, -2.5]])[0][0], HL([[-1, -2.5]])[0][1], U(2.4), U(3.2)), "ear", PAL.skin.s, headN);
var nearLeg = sideLeg("near_leg", side, PAL.skin, PAL.shorts, PAL.shoe);
var nearArm = sideArm("near_arm", side, PAL.skin);

// ---------- the front-view man (walks in and out) ----------
var H = buildHuman({ dumbbells: false });

// The bar, side-on: the near plate faces us, drawn over everything. It rides the bench while racked.
var benchF = benchPivot("bench_front"), bar = nul("bar", benchF.inner, 0, 0);
softBall("plate_big", bar, 0, 0, U(17), U(17), PLATE);
shape(ellipsePath(0, 0, U(11.5), U(11.5)), "plate_small", PLATE.s, bar);
softBall("hub", bar, 0, 0, U(3.4), U(3.4), METAL);
var drops = [0, 1].map(function (i) {
  var h = nul("sweat_" + i, null, 0, 0), d = shape(smoothL([[0, -6.4], [3.8, -1.2], [3, 2.4], [0, 3.8], [-3, 2.4], [-3.8, -1.2]], 0.9), "sweat", "#BFE3F2", h);
  api.set(d, { "scale.x": 0, "scale.y": 0 });
  return { h: h, d: d };
});

// ---------- pose solver ----------
var RAD = Math.PI / 180;
// Two-bone IK from S to target T; the joint bends toward pref. Returns design angles (deg) of both bones.
function ik2(S, T, l1, l2, pref) {
  var dx = T[0] - S[0], dy = T[1] - S[1], d = Math.sqrt(dx * dx + dy * dy);
  d = Math.max(Math.abs(l1 - l2) + 0.01, Math.min(l1 + l2 - 0.01, d));
  var base = Math.atan2(dy, dx), A = Math.acos((l1 * l1 + d * d - l2 * l2) / (2 * l1 * d)), best = null;
  [base + A, base - A].forEach(function (a1) {
    var E = [S[0] + l1 * Math.cos(a1), S[1] + l1 * Math.sin(a1)], score = (E[0] - S[0]) * pref[0] + (E[1] - S[1]) * pref[1];
    if (!best || score > best.score) best = { score: score, a1: a1, a2: Math.atan2(T[1] - E[1], T[0] - E[0]) };
  });
  return { a1: best.a1 / RAD, a2: best.a2 / RAD };
}
function keyLimb(L, f, P, ang, ex) {          // P: root joint (design), ang: bone angles, ex: ankle cancels the leg
  key(L.th || L.sh, f, { "position.x": X(P[0]), "position.y": Y(P[1]) });
  keyR(L.th || L.sh, f, -ang.a1);
  keyR(L.kn || L.el, f, -(ang.a2 - ang.a1));
  if (ex) keyR(L.an, f, ang.a2);
}
// pose: { hip, th (torso angle, design deg: -90 upright, 180 lying face up), ankle, hand, head (deg) }
function keyPose(f, p) {
  var u = [Math.cos(p.th * RAD), Math.sin(p.th * RAD)], v = [-u[1], u[0]];
  key(tor, f, { "position.x": X(p.hip[0]), "position.y": Y(p.hip[1]) });
  keyR(tor, f, -p.th);
  keyR(headN, f, p.head || 0);
  var S = [p.hip[0] + SHOULDER_U * u[0], p.hip[1] + SHOULDER_U * u[1]];
  var pref = [-v[0] - 0.5 * u[0], -v[1] - 0.5 * u[1]];       // elbow: toward his back and his hips
  var arm = ik2(S, p.hand, ARM1, ARM2, pref);
  keyLimb(nearArm, f, S, arm);
  keyLimb(farArm, f, [S[0] + FAR[0], S[1] + FAR[1]], arm);
  var leg = ik2(p.hip, p.ankle, THIGH, SHIN, [1, -0.2]);      // knee: forward
  keyLimb(nearLeg, f, p.hip, leg, true);
  keyLimb(farLeg, f, [p.hip[0] + FAR[0] - 1, p.hip[1] + FAR[1] + 2.5], leg, true);
}

// ---------- timeline (pose tracks as curves of the frame) ----------
var RACK = [-84, 271], TOP = [-74, 271], BOT = [-66, 302], MID = [-70, 287], BELLY = [-40, 306];
function track(pts) { var c = curve(pts); return c; }
var hipX = track([[66, 0], [84, 0], [100, 2], [196, 2], [212, 0]]);
var hipY = track([[66, 298], [70, 298], [82, 324], [84, 324], [100, 321], [196, 321], [212, 324], [224, 324], [234, 298]]);
var torA = track([[66, -90], [84, -90], [100, -180], [196, -180], [212, -90]]);
var ankX = track([[66, 0], [72, 0], [80, 38], [226, 38], [234, 0]]);
var headA = track([[66, 0], [96, 0], [100, 8], [108, 0], [192, 0], [198, -6], [206, 0], [234, 0], [238, 6]]);
// The hand (= the bar's centre while he holds it), as [frame, x, y] points.
var HAND = [[66, 2, 274], [72, 2, 274], [82, 20, 298], [86, 20, 298], [98, -40, 306], [100, BELLY[0], BELLY[1]],
  [106, RACK[0], RACK[1]], [108, RACK[0], RACK[1]], [111, -80, 265], [114, TOP[0], TOP[1]],
  [122, BOT[0], BOT[1]], [130, TOP[0], TOP[1]], [138, BOT[0], BOT[1]], [146, TOP[0], TOP[1]],
  [154, BOT[0], BOT[1]], [162, MID[0], MID[1]], [176, -71, 284], [184, TOP[0], TOP[1]],
  [188, -80, 265], [192, RACK[0], RACK[1]], [195, RACK[0], RACK[1]], [200, BELLY[0], BELLY[1]], [204, BELLY[0], BELLY[1]],
  [212, 20, 298], [224, 20, 298], [234, 2, 274]];
var handX = track(HAND.map(function (q) { return [q[0], q[1]]; })), handY = track(HAND.map(function (q) { return [q[0], q[2]]; }));
function grind(f) { return f > 162 && f < 177 ? (Math.floor(f / 2) % 2 ? 1.2 : -1.2) : 0; }   // stuck: the bar shakes
var holding = function (f) { return f >= 108 && f <= 192; };

for (var f = 64; f <= 238; f += 2) {   // every 2 frames (linear in between) keeps the file small
  var hand = [handX(f) + grind(f) * 0.5, handY(f) + grind(f)];
  keyPose(f, { hip: [hipX(f), hipY(f)], th: torA(f), ankle: [ankX(f), 378], hand: hand, head: headA(f) });
  // The bar sits on the hooks until he lifts it, and goes back on them (with a small bounce: the clank).
  var b = holding(f) ? hand : RACK;
  if (f >= 192 && f <= 198) b = [RACK[0], RACK[1] + [0, 0, -2.2, 0, 0.7, 0, 0][f - 192]];
  key(bar, f, { "position.x": X(b[0]), "position.y": Y(b[1]) });
}
[tor, headN].forEach(function (id) { linearize(id, "position.x"); linearize(id, "position.y"); linearize(id, RK); });
[nearArm, farArm].forEach(function (L) { linearize(L.sh, "position.x"); linearize(L.sh, "position.y"); linearize(L.sh, RK); linearize(L.el, RK); });
[nearLeg, farLeg].forEach(function (L) { linearize(L.th, "position.x"); linearize(L.th, "position.y"); linearize(L.th, RK); linearize(L.kn, RK); linearize(L.an, RK); });
linearize(bar, "position.x"); linearize(bar, "position.y");
key(bar, 0, { "position.x": X(RACK[0]), "position.y": Y(RACK[1]) });
keys(tor, "scale.y", [[200, 1], [206, 1.04], [214, 1]]);                       // a big breath after racking it

// Sweat flies off his forehead during the grind.
drops.forEach(function (d, i) {
  var a = 166 + i * 6, x0 = X(-104), y0 = Y(312);
  keys(d.d, "scale.x", [[a, 0], [a + 2, 1], [a + 11, 1], [a + 14, 0]]);
  keys(d.d, "scale.y", [[a, 0], [a + 2, 1], [a + 11, 1], [a + 14, 0]]);
  keys(d.h, "position.x", [[a, x0], [a + 14, x0 - U(10 + 8 * i)]]);
  keys(d.h, "position.y", [[a, y0], [a + 5, y0 + U(9)], [a + 14, y0 + U(4)]]);
});

// ---------- 1. walk in (0..52); the bench drops in behind him (46..64), he flinches ----------
cardWalkIn(H);
[bench, benchF].forEach(function (pv) {
  var top = U(300);
  key(pv.outer, 0, { "position.y": Y(382) + top }); key(pv.outer, 46, { "position.y": Y(382) + top });
  for (var g = 47; g <= 56; g++) key(pv.outer, g, { "position.y": Y(382) + top * (1 - easeIn((g - 46) / 10)) });
  linearize(pv.outer, "position.y");
  keys(pv.outer, "scale.y", [[55, 1], [57, 0.9], [60, 1.04], [63, 1]]);
  keys(pv.outer, "scale.x", [[55, 1], [57, 1.03], [60, 0.99], [63, 1]]);
  // ---------- 8. it lifts away (238..252) ----------
  key(pv.outer, 238, { "position.y": Y(382) });
  for (g = 239; g <= 252; g++) key(pv.outer, g, { "position.y": Y(382) + top * easeIn((g - 238) / 14) });
});
keys(H.body, "position.y", [[56, 0], [58, U(4)], [62, 0], [64, -U(1)], [66, 0]]);
keysR(H.headPv.outer, [[52, 0], [57, -6], [62, -6], [66, 0], [242, 0], [246, 5], [252, 0]]);

// ---------- 2. turn side-on (62..70), 3. sit (70..84), 4. lie back (84..100) ... 7. sit up, stand, turn back ----------
keys(H.rootPv.outer, "scale.x", [[62, 1], [66, 0], [238, 0], [242, 1]]);
keys(side, "scale.x", [[0, 0], [65, 0], [70, 1], [234, 1], [238, 0]]);

// ---------- 9. walk off ----------
cardWalkOut(H, WALK_OFF);

previews("bench", [30, 52, 58, 68, 78, 92, 104, 114, 122, 168, 192, 218, 232, 246]);
var gif = []; for (var gg = 0; gg <= END; gg += 2) gif.push(gg);
previews("ngif", gif, 75);
exportLottie("card_bench");
finish("card_bench");
