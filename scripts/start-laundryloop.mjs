import { existsSync } from "node:fs";
import { spawn } from "node:child_process";
import { fileURLToPath } from "node:url";
import { resolve } from "node:path";

const projectRoot = resolve(fileURLToPath(new URL("..", import.meta.url)));
const starterPath = resolve(projectRoot, "scripts", "start-laundryloop.ps1");
const systemRoot = process.env.SystemRoot || "C:\Windows";
const powershellPath = resolve(systemRoot, "System32", "WindowsPowerShell", "v1.0", "powershell.exe");
const websiteUrl = "http://127.0.0.1:5173";

if (process.platform !== "win32") {
  console.error("The one-command local runner is set up for Windows.");
  process.exit(1);
}

if (!existsSync(starterPath)) {
  console.error("The LaundryLoop startup file is missing from the scripts folder.");
  process.exit(1);
}

const startup = spawn(
  powershellPath,
  ["-NoProfile", "-ExecutionPolicy", "Bypass", "-File", starterPath, "-LaundryProjectPath", projectRoot],
  { cwd: projectRoot, stdio: "inherit", windowsHide: true },
);

startup.on("error", (error) => {
  console.error("LaundryLoop could not start:", error.message);
  process.exitCode = 1;
});

startup.on("exit", (code) => {
  if (code !== 0) {
    process.exitCode = code ?? 1;
    return;
  }

  console.log("Opening LaundryLoop in your browser...");
  const browser = spawn(
    "cmd.exe",
    ["/d", "/s", "/c", 'start "" "' + websiteUrl + '"'],
    { detached: true, stdio: "ignore", windowsHide: true },
  );
  browser.on("error", () => console.log("Open " + websiteUrl + " in your browser."));
  browser.unref();
});
