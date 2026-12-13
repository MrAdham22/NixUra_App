// Builds every new card scene in one run (each one clears the comp first). Set target.txt to card_all.
["card_dumbbells", "card_dumbbells_quick", "card_bench", "card_rope"].forEach(function (name) {
  T0 = 0; OUT.length = 0;
  try { eval(api.readFromFile(NX_ROOT + name + ".js")); }
  catch (e) { api.writeToFile(LOG_PATH, "ERR " + name + ": " + e + "\n" + (e.stack || "") + "\n", true); }
});
