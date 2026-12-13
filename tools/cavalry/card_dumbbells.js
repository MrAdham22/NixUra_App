// Workout card scenes 2 and 3, "dumbbell toss": he walks in with a dumbbell in each hand, curls them one arm at a time,
// then both together (the last rep is a shaky grind), swings them up and tosses them off both sides of the card.
// DB_FLEX (default true): a double-biceps flex before he walks off (card_dumbbells.json). card_dumbbells_quick.js sets
// it to false: he walks straight off (card_dumbbells_quick.json). 720x360, 30 fps, first and last frames empty.
eval(api.readFromFile(NX_ROOT + "human_rig.js"));
var FLEX = typeof DB_FLEX === "undefined" ? true : DB_FLEX;
var NAME = FLEX ? "card_dumbbells" : "card_dumbbells_quick";
var RELEASE = 190;                       // the frame he lets go
var WALK_OFF = FLEX ? 240 : 198;              // walk-off start
var END = WALK_OFF + 44;
cardSetup(END);
var H = buildHuman({});
var ARMS = H.ARMS, DROPS = addSweat(H);

var CURL = { a1: 80, a2: -112, bic: 1.6, bx: 1.02, dl: 1.03 };
var HEAVY = { a1: 82, a2: -104, bic: 1.85, bx: 1.04, dl: 1.06 };   // both arms, grinding: forearms not quite up
var WIND = { a1: 96, a2: 104, bic: 0.9 };                          // dumbbells swung back past the hips
var TOSS = { a1: -25, a2: -35, bic: 1.15, dl: 1.04 };              // arms up and out: the release
var OVER = { a1: -16, a2: -100, bic: 2.5, bx: 1.05, dl: 1.1 }, FLEXP = { a1: -12, a2: -95, bic: 2.25, bx: 1.03, dl: 1.07 };
var PUMP = { a1: -12, a2: -95, bic: 2.75, bx: 1.06, dl: 1.12 };

// ---------- 1. walk in (0..52) ----------
cardWalkIn(H);
ARMS.forEach(function (a) { keyArm(a, 56, ARM_REST); });

// ---------- 2. alternating curls, 4 reps of 18 (58..130) ----------
var bob = [[52, 0]];
for (var rep = 0; rep < 4; rep++) {
  var f0 = 58 + rep * 18, arm = ARMS[rep % 2];
  keyArm(arm, f0, ARM_REST); keyArm(arm, f0 + 9, CURL, 1); keyArm(arm, f0 + 18, ARM_REST);
  bob.push([f0 + 9, U(1.2)], [f0 + 18, 0]);
}
// ---------- 3. both arms: one clean rep, then a slow shaky one (130..176) ----------
ARMS.forEach(function (a) {
  keyArm(a, 130, ARM_REST); keyArm(a, 139, HEAVY, 1); keyArm(a, 148, ARM_REST);
  keyArm(a, 150, ARM_REST);
  // Grind: halfway by 158, stuck and shaking to 166, then up and back down.
  keyArm(a, 158, { a1: 84, a2: -40, bic: 1.6, bx: 1.03, dl: 1.05 });
  for (var f = 159; f <= 166; f++) keyArm(a, f, { a1: 84, a2: -40 - (f - 158) * 4 + (f % 2 ? 5 : -5), bic: 1.7, bx: 1.04, dl: 1.06 });
  keyArm(a, 170, HEAVY); keyArm(a, 177, ARM_REST);
});
bob.push([139, U(1.6)], [148, 0], [158, U(1)], [170, U(2)], [177, 0]);
keys(H.upper, "position.y", bob);
keySweat(DROPS, 160, 6);
keys(H.chest, "scale.y", [[170, 1], [176, 1.03], [184, 1]]);      // a breath before the toss

// ---------- 4. the toss (178..196): swing back, knees dip, swing up and let go at RELEASE ----------
ARMS.forEach(function (a) { keyArm(a, 178, ARM_REST); keyArm(a, 184, WIND, 1); keyArm(a, RELEASE, TOSS, 1); keyArm(a, RELEASE + 6, TOSS); });
keys(H.body, "position.y", [[178, 0], [184, -U(3)], [RELEASE - 1, U(1.5)], [RELEASE, 0], [RELEASE + 4, -U(1)], [RELEASE + 8, 0]]);
// The hand weights vanish at the release; a free copy of each takes over at the same spot and flies off, spinning.
ARMS.forEach(function (a) { keys(a.db, "scale.x", [[RELEASE - 1, 1], [RELEASE, 0]]); keys(a.db, "scale.y", [[RELEASE - 1, 1], [RELEASE, 0]]); });
[1, -1].forEach(function (sd) {
  var mirror = nul("free_side_" + (sd > 0 ? "r" : "l"), null, 0, 0);
  api.set(mirror, { "scale.x": sd });
  var fly = nul("free_dumbbell", mirror, 0, 0);
  dumbbellShapes(fly, H.PAL);
  var p0 = handAt(TOSS.a1, TOSS.a2, 1);
  key(fly, 0, { "scale.x": 0, "scale.y": 0 }); key(fly, RELEASE - 1, { "scale.x": 0, "scale.y": 0 });
  key(fly, RELEASE, { "scale.x": 1, "scale.y": 1 });
  for (var t = 0; t <= 14; t++) {
    key(fly, RELEASE + t, { "position.x": X(p0[0] + 27 * t), "position.y": Y(p0[1] - 9 * t + 0.9 * t * t) });
    keyR(fly, RELEASE + t, -TOSS.a2 - 26 * t);
  }
  linearize(fly, "position.x"); linearize(fly, "position.y"); linearize(fly, RK);
});

// ---------- 5. (FLEX) double-biceps flex, shine bursts (196..240) ----------
if (FLEX) {
  ARMS.forEach(function (a) {
    keyArm(a, 200, OVER); keyArm(a, 204, FLEXP); keyArm(a, 209, PUMP); keyArm(a, 215, FLEXP); keyArm(a, 220, PUMP);
    keyArm(a, 226, FLEXP); keyArm(a, 232, FLEXP); keyArm(a, 244, ARM_REST, 2);
    a.shine.forEach(function (s, i) {
      var burst = [[0, 0], [201 + i, 0], [204 + i, 1], [228, 1], [232, 0]];
      keys(s, "scale.x", burst); keys(s, "scale.y", burst);
    });
  });
  keys(H.chest, "scale.x", [[196, 1], [204, 1.05], [232, 1.05], [244, 1]]);
  keys(H.upper, "position.y", [[196, 0], [200, U(3.4)], [204, U(3)], [232, U(3)], [240, 0]]);
  keysR(H.headPv.outer, [[196, 0], [204, -2.5], [228, -2.5], [238, 0]]);
}

// ---------- 6. walk off the other side ----------
cardWalkOut(H, WALK_OFF);

previews(NAME, FLEX ? [30, 67, 139, 162, 186, 191, 195, 210, 250] : [30, 67, 139, 162, 186, 191, 195, 205, 225]);
var gif = []; for (var g = 0; g <= END; g += 2) gif.push(g);
previews(FLEX ? "dgif" : "qgif", gif, 75);
exportLottie(NAME);
finish(NAME);
