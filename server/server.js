const http = require("http");
const crypto = require("crypto");
const { execFile } = require("child_process");
const { promisify } = require("util");

const execFileAsync = promisify(execFile);
const port = Number(process.env.PORT || 8080);
const apiToken = process.env.API_TOKEN || "change-this-token";
const maxSessions = Number(process.env.MAX_SESSIONS || 10);
const sessions = new Map();
const startedAt = Date.now();

function json(response, status, value) {
  response.writeHead(status, {
    "content-type": "application/json",
    "cache-control": "no-store",
    "access-control-allow-origin": "*"
  });
  response.end(JSON.stringify(value));
}

function authorized(request) {
  const header = request.headers.authorization || "";
  return header === `Bearer ${apiToken}`;
}

async function run(args, timeout = 30000) {
  const result = await execFileAsync(args[0], args.slice(1), {
    timeout,
    maxBuffer: 16 * 1024 * 1024
  });
  return result.stdout.trim();
}

function sleep(ms) {
  return new Promise(resolve => setTimeout(resolve, ms));
}

async function readBody(request) {
  let body = "";
  for await (const chunk of request) body += chunk;
  if (!body) return {};
  return JSON.parse(body);
}

async function createSession() {
  if (sessions.size >= maxSessions) {
    throw new Error("Maximum active phone sessions reached");
  }

  const id = crypto.randomBytes(5).toString("hex");
  const name = `errorphone-${id}`;
  const image = process.env.REDROID_IMAGE || "redroid/redroid:11.0.0-latest";

  await run([
    "docker", "run", "-d", "--name", name,
    "--memory", process.env.PHONE_MEMORY || "2g",
    "--cpus", process.env.PHONE_CPUS || "1",
    "-p", "127.0.0.1::5555",
    "--privileged", image
  ], 120000);

  const endpoint = await run(["docker", "port", name, "5555/tcp"]);
  const hostPort = endpoint.split(":").pop();
  const adbEndpoint = `127.0.0.1:${hostPort}`;
  await run(["adb", "connect", adbEndpoint], 15000);

  let ready = false;
  for (let attempt = 0; attempt < 30; attempt++) {
    try {
      const result = await run(["adb", "-s", adbEndpoint, "shell", "getprop", "sys.boot_completed"], 5000);
      if (result === "1") {
        ready = true;
        break;
      }
    } catch (_) {}
    await sleep(1000);
  }

  if (!ready) {
    await run(["docker", "rm", "-f", name]);
    throw new Error("Android instance did not become ready");
  }

  const session = { id, name, adbEndpoint, createdAt: Date.now(), lastActiveAt: Date.now() };
  sessions.set(id, session);
  return session;
}

async function touchSession(session) {
  session.lastActiveAt = Date.now();
}

async function stopSession(id) {
  const session = sessions.get(id);
  if (!session) return false;
  sessions.delete(id);
  await run(["adb", "disconnect", session.adbEndpoint], 10000).catch(() => {});
  await run(["docker", "rm", "-f", session.name], 30000).catch(() => {});
  return true;
}

async function adbExec(session, args) {
  return execFileAsync("adb", ["-s", session.adbEndpoint, ...args], {
    timeout: 10000,
    maxBuffer: 16 * 1024 * 1024,
    encoding: "buffer"
  });
}

const server = http.createServer(async (request, response) => {
  if (request.method === "OPTIONS") {
    response.writeHead(204, {
      "access-control-allow-origin": "*",
      "access-control-allow-methods": "GET,POST,DELETE,OPTIONS",
      "access-control-allow-headers": "content-type,authorization"
    });
    return response.end();
  }

  const url = new URL(request.url, `http://${request.headers.host}`);
  if (url.pathname === "/api/status" && request.method === "GET") {
    return json(response, 200, {
      status: "ok",
      activeSessions: sessions.size,
      maxSessions,
      uptimeSeconds: Math.floor((Date.now() - startedAt) / 1000)
    });
  }

  if (!authorized(request)) return json(response, 401, { error: "Unauthorized" });

  if (url.pathname === "/api/sessions" && request.method === "POST") {
    try {
      const session = await createSession();
      return json(response, 201, session);
    } catch (error) {
      return json(response, 503, { error: error.message });
    }
  }

  const match = url.pathname.match(/^\/api\/sessions\/([a-z0-9]+)(\/.*)?$/);
  if (!match) return json(response, 404, { error: "Not found" });

  const session = sessions.get(match[1]);
  if (!session) return json(response, 404, { error: "Session not found" });
  const action = match[2] || "";

  try {
    await touchSession(session);

    if (action === "/screen" && request.method === "GET") {
      const result = await adbExec(session, ["exec-out", "screencap", "-p"]);
      response.writeHead(200, {
        "content-type": "image/png",
        "cache-control": "no-store",
        "access-control-allow-origin": "*"
      });
      return response.end(result.stdout);
    }

    if (action === "/touch" && request.method === "POST") {
      const body = await readBody(request);
      const x = Number(body.x);
      const y = Number(body.y);
      if (!Number.isFinite(x) || !Number.isFinite(y) ||
          x < 0 || x > 1 || y < 0 || y > 1) {
        return json(response, 400, { error: "x and y must be normalized from 0 to 1" });
      }
      const size = await run(["adb", "-s", session.adbEndpoint, "shell", "wm", "size"], 5000);
      const dimensions = size.match(/(\d+)x(\d+)/);
      if (!dimensions) return json(response, 500, { error: "Could not read Android screen size" });
      const px = Math.round(Number(dimensions[1]) * x);
      const py = Math.round(Number(dimensions[2]) * y);
      await run(["adb", "-s", session.adbEndpoint, "shell", "input", "tap", String(px), String(py)], 5000);
      return json(response, 200, { ok: true });
    }

    if (action === "/key" && request.method === "POST") {
      const body = await readBody(request);
      const key = Number(body.key);
      if (!Number.isInteger(key)) return json(response, 400, { error: "A numeric Android keycode is required" });
      await run(["adb", "-s", session.adbEndpoint, "shell", "input", "keyevent", String(key)], 5000);
      return json(response, 200, { ok: true });
    }

    if (action === "/text" && request.method === "POST") {
      const body = await readBody(request);
      const text = String(body.text || "");
      await run(["adb", "-s", session.adbEndpoint, "shell", "input", "text", text], 5000);
      return json(response, 200, { ok: true });
    }

    if (action === "/launch" && request.method === "POST") {
      const body = await readBody(request);
      const packageName = String(body.package || "").trim();
      if (!/^[a-zA-Z][a-zA-Z0-9_]*(\.[a-zA-Z][a-zA-Z0-9_]*)+$/.test(packageName)) {
        return json(response, 400, { error: "A valid Android package name is required" });
      }
      await run(["adb", "-s", session.adbEndpoint, "shell", "monkey",
        "-p", packageName, "-c", "android.intent.category.LAUNCHER", "1"], 10000);
      return json(response, 200, { ok: true, package: packageName });
    }

    if (action === "/install" && request.method === "POST") {
      const body = await readBody(request);
      const apkUrl = String(body.url || "").trim();
      if (!/^https?:\/\//i.test(apkUrl)) {
        return json(response, 400, { error: "An http(s) APK URL is required" });
      }
      const apkPath = `/tmp/errorphone-${session.id}.apk`;
      try {
        await run(["curl", "-fsSL", "--retry", "3", "-o", apkPath, apkUrl], 120000);
        await run(["adb", "-s", session.adbEndpoint, "install", "-r", apkPath], 120000);
      } finally {
        await run(["rm", "-f", apkPath], 10000).catch(() => {});
      }
      return json(response, 200, { ok: true });
    }

    if (action === "/apps" && request.method === "GET") {
      const result = await run([
        "adb", "-s", session.adbEndpoint, "shell",
        "pm", "list", "packages", "-3"
      ], 10000);
      const apps = result.split("\n")
        .map(line => line.replace(/^package:/, "").trim())
        .filter(Boolean);
      return json(response, 200, { apps });
    }

    if (action === "" && request.method === "DELETE") {
      await stopSession(match[1]);
      return json(response, 200, { ok: true });
    }
  } catch (error) {
    return json(response, 500, { error: error.message });
  }

  return json(response, 404, { error: "Not found" });
});

server.listen(port, "0.0.0.0", () => {
  console.log(`ErrorPhone server listening on http://0.0.0.0:${port}`);
});
