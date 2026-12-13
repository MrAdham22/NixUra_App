// Workout card scene 1, "barbell drop": plays over the workout card when a workout is recorded.
// He walks in, a barbell drops on him, the first squat is a shaky grind, then 3 clean squats, he throws the bar up
// out of the card and walks off the other side. One shot (first and last frames are empty). 720x360 (about the
// card's shape), 30 fps.
eval(api.readFromFile(NX_ROOT + "human_rig.js"));
var END = 236;
cardSetup(END);   // feet 15 px above the bottom edge, head about 70 px below the top
var BAR_Y = 208;   // design y of the bar on his traps
var PLATE = { b: "#862549", s: "#5C1838" };
var barbell = null, plates = [];
var H = buildHuman({ dumbbells: false, jointLegs: true, behindTorso: function (upper) {
  // Behind the shirt and the head: from the front, a back-squat bar shows above the shoulders and out to the hands.
  barbell = nul("barbell", upper, 0, Y(BAR_Y));
  shape(polyPath([[-U(80), -U(1.8)], [U(80), -U(1.8)], [U(80), U(1.8)], [-U(80), U(1.8)]]), "bar_shadow", HUMAN_PAL.bar.s, barbell);
  shape(polyPath([[-U(80), -U(0.5)], [U(80), -U(0.5)], [U(80), U(1.8)], [-U(80), U(1.8)]]), "bar", HUMAN_PAL.bar.b, barbell);
  [1, -1].forEach(function (m) {
    var p = nul("plates_" + (m > 0 ? "r" : "l"), barbell, 0, 0);
    function at(a, b) { return m > 0 ? [U(a), U(b)] : [-U(b), -U(a)]; }
    var c = at(56.5, 59), big = at(60, 65.5), small = at(66, 69.5), cap = at(69.5, 72);
    celRect("collar", p, c[0], c[1], -U(4.5), U(4.5), HUMAN_PAL.bar);
    celRect("plate_big", p, big[0], big[1], -U(17), U(17), PLATE);
    celRect("plate_small", p, small[0], small[1], -U(12.5), U(12.5), PLATE);
    celRect("bar_end", p, cap[0], cap[1], -U(2), U(2), HUMAN_PAL.bar);
    plates.push(p);
  });
} });
var ARMS = H.ARMS, headPv = H.headPv;

var DROPS = addSweat(H);

// ---------- arm poses (absolute design angles, see keyArm) ----------
var CATCH = { a1: -40, a2: -95, bic: 1.1, dl: 1.04 };          // hands up above the head, ready for the bar
var BAR = { a1: 40, a2: -97, bic: 1.05 };                      // gripping the bar on the traps
var STRAIN = { a1: 40, a2: -97, bic: 1.4, bx: 1.03, dl: 1.07 }; // same grip, everything flexed
var PRESS = { a1: -70, a2: -88, bic: 1.3, dl: 1.06 };          // arms straight up: the throw

// ---------- 1. walk in (0..52) ----------
cardWalkIn(H);

// ---------- 2. the bar drops (42..70) ----------
ARMS.forEach(function (a) {
  keyArm(a, 42, ARM_REST); keyArm(a, 50, CATCH, 1); keyArm(a, 56, CATCH);
  keyArm(a, 62, BAR, 1); keyArm(a, 72, BAR);
});
var TOP = Y(BAR_Y) + 200, CATCH_Y = Y(172), REST_Y = Y(BAR_Y), PRESS_Y = Y(163);
key(barbell, 0, { "position.y": TOP }); key(barbell, 46, { "position.y": TOP });
for (var f = 47; f <= 56; f++) key(barbell, f, { "position.y": TOP - (TOP - CATCH_Y) * easeIn((f - 46) / 10) });
for (f = 57; f <= 62; f++) key(barbell, f, { "position.y": CATCH_Y + (REST_Y - CATCH_Y) * easeOut((f - 56) / 6) });
keys(barbell, "scale.y", [[55, 1], [57, 0.8], [60, 1.06], [63, 1]]);          // squash on the catch
keys(barbell, "scale.x", [[55, 1], [57, 1.04], [60, 0.99], [63, 1]]);
plates.forEach(function (p) { keys(p, "position.y", [[56, 0], [58, -U(4)], [61, U(1.8)], [64, -U(0.6)], [67, 0]]); });   // whippy bar

// ---------- 3. first squat: a slow, shaky grind (72..116); 4. three clean squats (118..166) ----------
ARMS.forEach(function (a) { keyArm(a, 80, BAR); keyArm(a, 88, STRAIN); keyArm(a, 112, STRAIN); keyArm(a, 120, BAR); });
// 5. the throw (166..192): dip, drive up onto the toes, press the bar off, land.
ARMS.forEach(function (a) { keyArm(a, 168, BAR); keyArm(a, 176, PRESS, 1); keyArm(a, 184, PRESS); keyArm(a, 194, ARM_REST, 2); });
var depth = curve([
  [56, 0], [60, 9, easeOut], [70, 0],                                   // impact: knees buckle under the bar
  [72, 0], [88, 22], [96, 22], [104, 12], [108, 11.5], [116, 0],         // grind down, sticking point, grind up
  [118, 0], [126, 20], [134, 0], [142, 20], [150, 0], [158, 20], [166, 0],
  [170, 9], [176, -3, easeOut], [182, 0, easeIn], [184, 4, easeOut], [192, 0],
]);
var grind = curve([[84, 0], [88, 1], [110, 1], [114, 0]]);
function shake(f) { return (Math.floor(f / 2) % 2 ? 1 : -1) * 1.5 * grind(f) + (f >= 88 && f <= 96 ? 0.4 * Math.sin(f * 1.7) : 0); }
for (f = 52; f <= 192; f += (f >= 54 && f < 72) || (f >= 84 && f < 116) || (f >= 166) ? 1 : 2) keySquat(H, f, depth(f), shake(f));
linearizeSquat(H);
keys(H.chest, "scale.y", [[116, 1], [122, 1.035], [130, 1]]);   // a big breath after the grind

keySweat(DROPS, 96, 7);

// The bar rides up with the hands, leaves them at 176 and flies up out of the card, spinning.
key(barbell, 168, { "position.y": REST_Y });
key(barbell, 0, { "position.x": 0 }); key(barbell, 176, { "position.x": 0 });   // level and centred until the throw
keyR(barbell, 0, 0); keyR(barbell, 176, 0);
for (f = 169; f <= 176; f++) key(barbell, f, { "position.y": REST_Y + (PRESS_Y - REST_Y) * easeOut((f - 168) / 8) });
for (f = 177; f <= 196; f++) {
  var t = f - 176;
  key(barbell, f, { "position.y": PRESS_Y + 19 * t - 0.15 * t * t, "position.x": 2.2 * t });
  keyR(barbell, f, -13 * t);
}
linearize(barbell, "position.y"); linearize(barbell, "position.x"); linearize(barbell, RK);

// ---------- 6. walk off the other side (192..236) ----------
cardWalkOut(H, 192);

previews("barbell", [20, 50, 56, 60, 88, 104, 126, 172, 178, 186, 210]);
var gif = []; for (var g = 0; g <= END; g += 2) gif.push(g);
previews("bgif", gif, 75);
exportLottie("card_barbell");
finish("card_barbell");
