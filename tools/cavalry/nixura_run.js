// Runs tools/cavalry/lib.js and then the character named in tools/cavalry/target.txt.
var NX_ROOT = "D:/Career_development/Claude_app_dev/Habbit_app_merged2/Habbit_app2/.claude/worktrees/good-habit-typing-animation-a6543f/tools/cavalry/";
var NX_TARGET = String(api.readFromFile(NX_ROOT + "target.txt")).trim();
try {
  eval(api.readFromFile(NX_ROOT + "lib.js") + "\n" + api.readFromFile(NX_ROOT + NX_TARGET + ".js"));
} catch (e) {
  api.writeToFile("C:/Users/Mega Store/AppData/Roaming/Cavalry/nixura_build_log.txt", "ERR " + NX_TARGET + ": " + e + "\n" + (e.stack || ""), true);
}
