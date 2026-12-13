// Workout card scene 5, "jump rope": he walks in holding a rope, skips steadily, speeds up, trips on the rope, shakes it
// off, finishes with a double-under, hangs the rope around his neck and walks off. 720x360, 30 fps, first and last
// frames empty.
// The rope (front view) is one tall loop from hand to hand. scale.y = cos(phase) swings it: 1 = over his head,
// -1 = under his feet. It passes in front of him on the way down and behind him on the way up, so there are two
// copies, one behind the body and one in front, and only one shows at a time (switched at the top and the bottom,
// where both look the same).
eval(api.readFromFile(NX_ROOT + "human_rig.js"));
var WALK_OFF = 240, END = WALK_OFF + 44;
cardSetup(END);
var ROPE_Y = 252, ROPE_COL = { b: "#E8BCB9" };
var ROPE = { a1: 80, a2: 20, bic: 0.9 };            // hands out at hip height: handAt(80, 20) = (49.5, 252)
var NECK = { a1: 100, a2: -70, bic: 1.1 };          // hands on the rope at the chest: handAt(100, -70) = (24.5, 220)

function ropeCopy(name, parent) {
  var anchor = nul(name + "_anchor", parent, 0, Y(ROPE_Y));   // where the hands hold it; scale.x = how far apart
  var vis = nul(name + "_vis", anchor, 0, 0);                 // scale.x 0 / 1: hidden / shown
  var arc = nul(name + "_arc", vis, 0, 0);                    // scale.y: the swing
  var c = [], n = 28, i, s;
  for (i = 0; i <= n; i++) {
    s = Math.PI * i / n;
    var cs = Math.cos(s);
    c.push([52 * (cs < 0 ? -1 : 1) * Math.pow(Math.abs(cs), 0.7), -128 * Math.sin(s)]);
  }
  var outer = [], inner = [];
  for (i = 0; i <= n; i++) {
    var a = c[Math.max(0, i - 1)], b = c[Math.min(n, i + 1)], dx = b[0] - a[0], dy = b[1] - a[1], l = Math.sqrt(dx * dx + dy * dy) || 1;
    outer.push([c[i][0] - dy / l * 1.5, c[i][1] + dx / l * 1.5]); inner.push([c[i][0] + dy / l * 1.5, c[i][1] - dx / l * 1.5]);
  }
  shape(polyPath(L(outer.concat(inner.reverse()))), "rope", ROPE_COL.b, arc);
  return { anchor: anchor, vis: vis, arc: arc };
}
var back = null, front = null;
var H = buildHuman({ dumbbells: false, jointLegs: true,
  behindBody: function (squat) { back = ropeCopy("rope_back", squat); },
  inFront: function (squat) { front = ropeCopy("rope_front", squat); } });
var ARMS = H.ARMS;

// ---------- the jumps: apex frame, period, height (design units the feet leave the floor) ----------
var JUMPS = [[72, 12, 8], [84, 12, 8], [96, 12, 8], [108, 12, 8], [117, 9, 6], [126, 9, 6], [135, 9, 6],
  [182, 12, 8], [194, 12, 8], [209, 26.7, 20]];
function depth(f) {                        // > 0 knees bent, feet down; < 0 in the air
  for (var i = 0; i < JUMPS.length; i++) {
    var j = JUMPS[i], p = (f - j[0]) / j[1];
    if (Math.abs(p) < 0.3) return -j[2] * (1 - (p / 0.3) * (p / 0.3));
    if (Math.abs(p) <= 0.5) return 3 * Math.sin(Math.PI * (Math.abs(p) - 0.3) / 0.2);
  }
  return trip(f);
}
// The trip (144..170): the rope catches his shins, his knees buckle, he wobbles.
var trip = curve([[140, 0], [144, 0], [148, 10, easeOut], [156, 4], [166, 0]]);
// Rope phase: pi + 2 pi k at the k-th apex (under his feet), on top halfway between. Stuck at the trip.
var PI = Math.PI;
function lin(t) { return t; }
var phase = curve([[0, -PI], [58, -PI], [72, PI, lin], [108, 7 * PI, lin], [135, 13 * PI, lin],
  [144, 15 * PI, lin],                                                   // he jumps late: it hits his shins and stops
  [170, 15 * PI], [182, 17 * PI, lin], [194, 19 * PI, lin], [200, 20 * PI, lin],
  [218, 24 * PI, lin],                                                   // double-under: two turns in one jump
  [224, 25 * PI, easeOut]]);
var amp = curve([[52, 0.8], [58, 0.8], [64, 1]]);           // hanging loop at the walk-in is a little shorter
var ropeUp = curve([[226, 0], [238, 1]]);                    // 0 = in the hands' rope pose, 1 = round his neck

// ---------- 1. walk in (0..52), rope hanging behind ----------
ARMS.forEach(function (a) { keyArm(a, 0, ROPE); keyArm(a, 52, ROPE); });
cardWalkIn(H, true);

var shown = null;
for (var f = 0; f <= END; f++) {
  var ph = phase(f), sy = Math.cos(ph) * amp(f), d = f >= 52 && f <= 230 ? depth(f) : 0;
  // Which copy: in front on the way down (sin > 0), behind on the way up; fixed while it hangs or is stuck.
  var isFront = Math.sin(ph) > 1e-6;
  if (f < 58) isFront = false;
  if (f >= 144 && f < 170) isFront = true;
  if (f >= 224) isFront = true;
  var up = ropeUp(f);
  if (f >= 224) sy = -1 + 0.45 * up;
  [back, front].forEach(function (r) {
    key(r.arc, f, { "scale.y": sy });
    key(r.anchor, f, { "position.y": Y(ROPE_Y + (220 - ROPE_Y) * up), "scale.x": 1 + (0.49 - 1) * up });
  });
  if (shown !== isFront) {
    key(front.vis, f, { "scale.x": isFront ? 1 : 0 }); key(back.vis, f, { "scale.x": isFront ? 0 : 1 });
    if (f > 0) { key(front.vis, f - 1, { "scale.x": isFront ? 0 : 1 }); key(back.vis, f - 1, { "scale.x": isFront ? 1 : 0 }); }
    shown = isFront;
  }
  if (f >= 52 && f <= 230 && f % 2 === 0) {   // body every 2 frames; the rope itself every frame
    keySquat(H, f, d, 0);
    var air = Math.max(0, -d);
    key(H.shadow, f, { "scale.x": 1 - 0.018 * air, "scale.y": 1 - 0.018 * air });
    // Wrists turn small circles with the rope.
    if (f >= 58 && f < 224 && !(f >= 144 && f < 170)) ARMS.forEach(function (a) { keyArm(a, f, { a1: ROPE.a1 + 2 * Math.cos(ph), a2: ROPE.a2 + 9 * Math.sin(ph), bic: 0.95 }); });
  }
}
[back, front].forEach(function (r) { linearize(r.arc, "scale.y"); linearize(r.anchor, "position.y"); linearize(r.anchor, "scale.x"); });
linearizeSquat(H);
ARMS.forEach(function (a) { linearize(a.sh, RK); linearize(a.el, RK); });

// ---------- the trip (144..170): wobble, a foot lifts, head shake ----------
ARMS.forEach(function (a) { keyArm(a, 144, ROPE); keyArm(a, 148, { a1: 74, a2: 6, bic: 1 }); keyArm(a, 160, ROPE); keyArm(a, 169, ROPE); });
keysR(H.rootPv.outer, [[52, 0], [144, 0], [148, 6], [152, -4.5], [156, 2.5], [160, 0]]);
keys(H.LEGS[0].outer, "scale.y", [[145, 1], [148, 0.86], [153, 1]]);
keysR(H.headPv.outer, [[52, 0], [158, 0], [160, 7], [162, -7], [164, 7], [166, -6], [168, 0]]);
keys(H.chest, "scale.y", [[218, 1], [224, 1.035], [232, 1]]);   // a breath after the double-under

// ---------- 2. rope round the neck (226..238), 3. walk off with the hands on it ----------
ARMS.forEach(function (a) { keyArm(a, 224, ROPE); keyArm(a, 238, NECK, 2); });
cardWalkOut(H, WALK_OFF, true);

previews("rope", [30, 66, 72, 78, 117, 146, 152, 162, 205, 209, 213, 230, 238, 260]);
var gif = []; for (var g = 0; g <= END; g += 2) gif.push(g);
previews("rgif", gif, 75);
exportLottie("card_rope");
finish("card_rope");
