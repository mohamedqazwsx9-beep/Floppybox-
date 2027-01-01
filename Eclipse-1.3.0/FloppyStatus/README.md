# FloppyStatus 1.0.0

FloppyStatus samples Paper on the game thread every 400 ticks. A separate sender signs the report and sends it over HTTPS. The report contains the timestamp, running state, player count and limit, one-minute TPS, JVM uptime and Minecraft version. It contains no player names, UUIDs, addresses or chat.

The included Cloudflare Worker runs separately from Falix. A SQLite Durable Object retains the Discord message ID and the last report. It edits one embed in channel **1588337131682529383**. After 75 seconds without a report, the alarm changes the message to **Offline · heartbeat lost**. A clean stop sends **Stopped**. A fresh report recovers the card. Lost connectivity, a prolonged tick stall or a failing monitor can affect this signal. The timeout indicates lost contact and cannot establish why the server stopped.

## 1. Install in local mode first

Copy the supplied FloppyStatus.jar to plugins during a planned stop and start Paper. In the console run `floppystatus`. In game, operators can use `/floppystatus`. The output gives the metrics and monitor acknowledgement age. With no endpoint it reports local only. Local mode sends nothing. The permission is floppystatus.admin.

## 2. Configure the external monitor

Use an account you control. The steps below require an existing Workers account with SQLite Durable Objects available. Check the limits of your plan before publishing. No Cloudflare account, webhook, token or paid service is included.

1. In Discord, open the status channel's settings → Integrations → Webhooks. Create a dedicated incoming webhook for this channel and copy its URL privately. Keep it out of Minecraft, GitHub, logs and support chats. A channel number cannot authorize posts.
2. Generate a new 32-byte random secret in a trusted password manager, represented as 64 lowercase hex characters. One local option is `openssl rand -hex 32`. Save this secret privately for both the Worker and Paper. Keep it distinct from the Discord URL.
3. On a trusted computer with Node 24, open the supplied FloppyStatus/monitor folder. Run the following separately. Wrangler prompts for each value privately. Enter the shared hex secret at the first prompt and the Discord URL at the second. Use the same Worker name throughout. If this name belongs to an existing project, change the name in wrangler.toml first.

```sh
npx wrangler@4 login
npx wrangler@4 deploy
npx wrangler@4 secret put STATUS_SECRET
npx wrangler@4 secret put DISCORD_WEBHOOK
```

The initial deployment rejects requests until the secrets are present. The Worker verifies the actual webhook channel before posting. The URL must begin with https://discord.com/api/webhooks/ and have no query string. Redirects are rejected. The Worker never returns the webhook. Alarms retry failed deliveries after one minute. Discord needs to permit the webhook in the target channel. A deleted card is recreated on the next update.

## 3. Connect Paper

1. Stop Paper. In plugins/FloppyStatus/config.yml set `endpoint` to the HTTPS URL Wrangler printed, with `/heartbeat` appended. Leave off any query string. You can instead use FLOPPY_STATUS_URL if your panel supports environment variables.
2. Set FLOPPY_STATUS_SECRET on the server if supported. Otherwise create plugins/FloppyStatus/heartbeat.secret **outside git-test**, restricted to trusted server administrators, containing just the same 64 characters. Never put the webhook there. Keep panel backups private.
3. Start Paper and wait for “External monitor acknowledged status.” Check `floppystatus` and the Discord channel. Acknowledgement means the report reached the Worker. Confirm the embed separately. It should update in place every 20 seconds under normal TPS. An unconfigured webhook, wrong channel or revoked webhook can prevent Discord delivery.
4. To test the deadline, use the included simulated-clock tests or an isolated staging copy with a separate Worker, test channel and matching channel ID. Interrupt the staging heartbeat connection while the sender is running. For a live check, observe the next unexpected outage. Do not crash production for a test. Use `npx wrangler@4 tail` for sanitized delivery warnings. If needed, rotate the webhook in Discord and update only the Worker secret. If the signing secret leaks, replace it in both locations.

## Build and tests

Run `bash build.sh` from FloppyStatus using JDK 21, Node 24, Python 3 and unzip. Set ECJ to the Eclipse compiler JAR, LIBS to the directory containing Paper API 1.21.11 and Adventure dependencies, and BC to the BungeeCord chat JAR from Paper. Run `node test/monitor.test.mjs` after the build for individual checks. Tests use synthetic inputs, a simulated clock and mocked Discord. No live credentials are needed.
