// Human: walks in from the start side, then 4 alternating dumbbell curls and a double-biceps flex.
// 400x500, 30 fps. Frames 0..WALK = walk-in (play once); WALK..end = workout (loops seamlessly).
CFG.S = 2; CFG.YC = 277;
// One seamless loop: walk in from the start side, work out, walk off the end side. First and last frames are
// both empty (figure off-screen), so the file can repeat forever in the background.
var WALK = 5 * 13 + 12;   // strideWalk: steps * stepLen + settle
var WORK = 186;           // curls + flex
var BREATHE = 14;          // short breath after the flex, before he leaves
var LEAVE = BREATHE + 6 * 14;   // breath + calmer 6-step walk-out
setupComp(400, 500, WALK + WORK + LEAVE, "#1D1A39");

eval(api.readFromFile(NX_ROOT + "human_rig.js"));
var H = buildHuman({});
var rootPv = H.rootPv, body = H.body, upper = H.upper, chest = H.chest, headPv = H.headPv, LEGS = H.LEGS, ARMS = H.ARMS;

// ---------- animation ----------
var POSE = {
  rest: ARM_REST,
  curl: { a1: 80,  a2: -112, bic: 1.6,  bx: 1.02, dl: 1.03 },
  over: { a1: -16, a2: -100, bic: 2.5,  bx: 1.05, dl: 1.1 },    // overshoot: the peak pops up big
  flex: { a1: -12, a2: -95,  bic: 2.25, bx: 1.03, dl: 1.07 },
  pump: { a1: -12, a2: -95,  bic: 2.75, bx: 1.06, dl: 1.12 },
};
// Walk-in: 5 steps. The arm opposite the swinging leg comes forward (elbow bends, hand rises a little),
// the other swings back nearly straight; forearms trail by 2 frames.
var FWD = ARM_FWD, BACK = ARM_BACK;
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
