# NETWORKING.md — connecting the app to the outside world

**Status: v2.1. Not built yet.** The app currently has no `INTERNET` permission and no network
code, and must not gain either until the v2.1 gate is met (see `CLAUDE.md`).

This document exists so that when it is built, it is built once and correctly.

---

## What is actually being connected

There is no server and no cloud account. The only network hop is the phone talking to a
language model running on the PC's GPU, over the home WiFi.

```
   Phone                                  PC (Windows, 4GB GPU)
 ┌──────────────┐                       ┌──────────────────────┐
 │  FitTrack    │   HTTP over LAN       │  Ollama              │
 │  Review tab  │ ────────────────────▶ │  listening on :11434 │
 │              │ ◀──────────────────── │  llama3.2:3b         │
 └──────────────┘   NDJSON stream       └──────────────────────┘
        same WiFi network, nothing leaves the house
```

**Consequence to design around:** this works at home and nowhere else. That is acceptable
because a weekly review is a Sunday-evening activity. It is not acceptable for anything on the
gym floor, which is why nothing on the logging path may ever depend on the network.

---

## Part 1 — Server side (Windows)

### 1.1 Make Ollama listen beyond localhost

By default Ollama binds `127.0.0.1` and the phone gets *connection refused*. Set the
environment variable, then **fully quit Ollama from the system tray and relaunch it** — a new
terminal is not enough, the background service must restart.

```bat
setx OLLAMA_HOST "0.0.0.0"
```

### 1.2 Open the port on the firewall

```bat
netsh advfirewall firewall add rule name="Ollama LAN" dir=in action=allow protocol=TCP localport=11434 profile=private
```

`profile=private` matters. Never open this on a public profile.

### 1.3 Find the PC's LAN address

```bat
ipconfig
```
Take the **IPv4 Address** on the active adapter — typically `192.168.x.x` or `10.x.x.x`.

### 1.4 Pull a model that fits 4GB

```bat
ollama pull llama3.2:3b
ollama list
```

`tinyllama` and `orca-mini` are already installed and are both too weak to be worth the
plumbing. Model options and VRAM figures: `00-planning/plan.md`.

### 1.5 Verify before writing any Kotlin

From a browser on the **phone**, open `http://<PC-IP>:11434/api/tags`. A JSON list of models
means the whole server side is done. If that page does not load, no amount of app code will fix
it — stop and fix the server first.

---

## Part 2 — Android side

### 2.1 Permission

```xml
<uses-permission android:name="android.permission.INTERNET" />
```

That is the only one needed. `ACCESS_NETWORK_STATE` is not required.

### 2.2 Cleartext HTTP

Android blocks plain HTTP by default, and Ollama speaks plain HTTP on the LAN. Since the
server address is a user setting that can change, a fixed allow-list of IPs will not hold up.

**The right shape:** permit cleartext in the **debug build only**, and leave the release build
locked down. Create `app/src/debug/res/xml/network_security_config.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<network-security-config>
    <base-config cleartextTrafficPermitted="true" />
</network-security-config>
```

and reference it from a debug manifest at `app/src/debug/AndroidManifest.xml`:

```xml
<application android:networkSecurityConfig="@xml/network_security_config" />
```

**Do not** set `android:usesCleartextTraffic="true"` on the main manifest. That turns the
protection off for every build, forever, including any release APK.

### 2.3 Where the address lives

The PC's IP belongs in `SharedPreferences` via `Repo`, entered on the Review screen, next to a
**Test connection** button that calls `GET /api/tags` and lists the models it found. Never a
constant in code — home IPs move, and a hardcoded one turns a 5-second fix into a rebuild.

---

## Part 3 — API contract

### 3.1 Health check

```
GET http://<host>:11434/api/tags
```
```json
{ "models": [ { "name": "llama3.2:3b", "size": 2019393189 } ] }
```

Used by **Test connection**. Show the returned model names — it proves reachability *and*
tells you which model string to send.

### 3.2 Generation

```
POST http://<host>:11434/api/chat
Content-Type: application/json
```
```json
{
  "model": "llama3.2:3b",
  "stream": true,
  "options": { "num_ctx": 4096, "temperature": 0.3 },
  "messages": [
    { "role": "system", "content": "<review instructions + already-known rule findings>" },
    { "role": "user",   "content": "<the week digest>" }
  ]
}
```

`num_ctx` above 4096 will not fit alongside a 3B model in 4GB. `temperature` stays low — this
is a factual summary, not creative writing.

### 3.3 Streaming response

NDJSON: one JSON object per line, not a JSON array. Read line by line.

```json
{"message":{"role":"assistant","content":"Three"},"done":false}
{"message":{"role":"assistant","content":" sessions"},"done":false}
{"done":true,"total_duration":8241000000,"eval_count":142,"eval_duration":7100000000}
```

Append `message.content` as each line arrives. The final `done:true` object carries the timing
counters — surface `eval_count` and `eval_duration` in the debug strip; tokens/sec is the
number that tells you whether the model actually fit in VRAM or spilled into system RAM.

---

## Part 4 — Client shape

One new dependency: OkHttp. Justified because the streaming line-reader is genuinely
unpleasant to write against `HttpURLConnection`.

```
data/OllamaClient.kt     tags(), chatStream(): Flow<String>
data/CoachDigest.kt      builds the week digest from the existing tables
ui/ReviewViewModel.kt    holds rule output + model output side by side
```

**Timeouts** — the defaults are wrong for this and will bite:

| Timeout | Value | Why |
|---|---|---|
| connect | 3 s | Wrong IP or PC asleep should fail fast, not hang |
| read | 180 s | A 3B model on a 4GB GPU writing 150 words takes 20–60 s; first token after a cold model load can take longer |
| write | 10 s | Requests are small |

All network work off the main thread, inside `withContext(Dispatchers.IO)`, exposed as a
`Flow<String>` the ViewModel collects.

---

## Part 5 — Failure states, and what to show

Every one of these will happen. None should look like a crash.

| Condition | What to show |
|---|---|
| No server address configured | "Set your PC's address to enable the AI second opinion." |
| `ConnectException` | "Can't reach your PC at `<ip>`. Is it awake and on the same WiFi?" |
| `SocketTimeoutException` on connect | Same as above — usually a stale IP |
| `SocketTimeoutException` on read | "The model is taking too long. It may be too large for 4GB." |
| HTTP 404 on `/api/chat` | "Model `<name>` isn't installed. Run `ollama pull <name>`." |
| Phone on mobile data, not WiFi | "This needs your home WiFi." Detect before dialling |
| Anything else | Show the exception text in the debug strip. Do not swallow it |

**The rules-based review must render in full regardless.** The model is an add-on to a screen
that already works offline — never a prerequisite for it.

---

## Part 6 — Security

Small surface, but be clear-eyed about it:

- **Ollama has no authentication.** Anyone on the WiFi can send it prompts. On a home network
  that is an accepted risk; on a shared or office network it is not.
- **Never port-forward 11434, and never expose it through a tunnel.** It is an unauthenticated
  inference endpoint. If remote access ever becomes necessary, that is a VPN problem, not a
  firewall-rule problem.
- **Plain HTTP is acceptable here** because the traffic never leaves the LAN and contains
  nothing more sensitive than how much you bench. It would not be acceptable for anything else.
- **Nothing is sent to any third party.** No analytics, no crash reporting, no accounts. The
  model runs on hardware you own, and that is the entire point of doing it this way.

---

## Part 7 — Router-level gotcha

If `/api/tags` loads on the PC's own browser but not the phone's, and the firewall rule is in
place, the router is separating the devices. Common causes:

- **AP isolation / client isolation** enabled in the router's wireless settings
- The phone is on a **guest network**, which is isolated by design
- Phone on 5 GHz and PC on a wired VLAN that the router does not bridge

Check that both devices show the same first three octets in their IP addresses. If they do not,
they are on different subnets and nothing in the app can bridge that.
