# NexAlarm MCP

Premium users can connect Codex and ChatGPT to **https://login.nex11.me/mcp** using OAuth. The Android app must be upgraded to the version with Room schema 10 (`1.2.0-beta.1`+, `capabilities=3`) for alarm groups and batch operations, opened while signed in, and registered on each target phone.

## Connect

```sh
codex mcp add nexalarm --url https://login.nex11.me/mcp
codex mcp login nexalarm
```

For ChatGPT, use the supported custom MCP/Plugins flow with OAuth when Developer mode is available to the account/workspace. Follow the [connection guide](https://login.nex11.me/mcp-connect). This uses a private connection; no GPT Store or public-directory submission is required. The guide provides copyable name and URL fields. OpenAI currently documents no arbitrary-MCP URL that prefills the add-plugin form; do not invent an install URL or promise automatic filling. Never put passwords or access tokens into prompts or plugin configuration.

## Tools and delivery

- `list_alarms`: full `client_id`, all cloud groups and alarms (including phone-created alarms), effective enabled states (`alarm.isEnabled && group.isEnabled`), current versions, device count, per-phone exact/fallback/unconfirmed counts and local clocks. Enabled is not evidence of scheduling.
- `list_groups`: lightweight summary of all groups (name, emoji, color, master switch `is_enabled`, alarm counts).
- `create_alarm` / `create_alarms`: single or batch (1–20) alarm creation with hour/minute, optional `date` (`YYYY-MM-DD`) OR `repeat_days` (Mon=1…Sun=7), `group_id`/`group_name`, title, volume, vibrate-only, snooze (`snooze_enabled`, `snooze_delay`, `max_snooze_count`), and `keep_after_ringing`. Include a unique `idempotency_key` and reuse it on retries.
- `update_alarm`: `client_id`, `changes` object and idempotency key. Unspecified fields survive; `date:null` clears a date and `group_id:null` ungroups an alarm.
- `cancel_alarms`: **non-destructive** cancellation (`is_enabled=false` on target alarm(s), or disabling a group master switch while preserving individual alarm on/off memory). Default tool for conversational "取消／關掉／停用".
- `setup_alarm_group`: one-shot create/update of a complete group (name, emoji, `#RRGGBB` color, master toggle `is_enabled`, optional `defaults`, and 0–30 alarms; `unlisted_action` defaults to `"keep"`, supports `"disable"` without deleting or `"delete"` only on explicit deletion requests).
- `update_group`: toggle a group's master switch (`is_enabled`), rename, or edit emoji/color by `group_id` or `group_name`.
- `delete_alarm` / `delete_alarms` / `delete_group`: **destructive** removal; only call when the user explicitly asks to delete ("刪除／刪掉"). `delete_group` keeps alarms ungrouped unless `delete_alarms=true`.
- `get_delivery_status`: operation ID.

Mutations snapshot currently registered phones and return their receipts after at most 20 seconds of waiting (plus a bounded push attempt). `complete:true` requires every phone to confirm exact scheduling, cancellation, or metadata sync (`scheduled`/`cancelled`/`synced`). `fallback` is inexact scheduling; `pending`, `failed` and `superseded` are not success. With no registered phones, cloud state is saved but completion is false. Devices on older schema 9 (`capabilities=2`) continue supporting single ungrouped alarms and report an upgrade-required failure on group/batch operations.

Times use **each phone's local timezone**. A dated alarm preserves its calendar date; an overdue date is rejected by the phone instead of rolling into tomorrow. DST gaps shift forward and overlaps choose the first occurrence. Relative dates must be resolved explicitly; ask the user if phones' local dates make the request ambiguous.

Push is a hint to fetch authenticated commands, never an alarm payload or account credential. Foreground and periodic synchronization recover missed delivery. Force-stopped/offline phones cannot be guaranteed immediate delivery. Device receipts attest submission to Android's scheduler, not future ringing.

## Backend deployment

The existing `nex11-auth.service` runs the Python source in the sibling `auth` repository. It owns MCP, OAuth, device registration and receipts. Install that repository's pinned-compatible dependencies. Configure `GOOGLE_APPLICATION_CREDENTIALS` to a private Firebase service-account file for the same project as Android, grant FCM sending permissions, and enable the FCM HTTP v1 API. Credentials and Android signing material stay outside Git. Without credentials, operations remain pending until the phone polls.

OAuth discovery uses the canonical login origin and MCP resource. New MCP grants use PKCE S256, one-hour access tokens and rotating 30-day refresh tokens; revocation and Premium checks apply on every request. Existing REST clients and legacy token grants remain compatible. Old sync clients do not receive dated alarms and cannot strip their dates.

## Validation

Backend: isolated `pytest tests` in the auth repository, with FCM mocked.

Android: `./gradlew test assembleDebug`; migration instrumentation: `./gradlew connectedAndroidTest` with an isolated test app on a connected device. Cover foreground/background, Doze, timezone changes, expired dates, fallback permissions, two phones, offline recovery, token rotation and logout.

User verification: connect both Codex and ChatGPT with a test Premium account, create a dated and a weekly alarm, confirm every phone's receipt, update, delete, and revoke access. No production alarm should be created as a health check.

## Current verification limits

No connected Android device, Tabbit browser launcher or Firebase server sending credentials were available during implementation. Real FCM delivery, Doze behavior, UI screenshots and account-level Codex/ChatGPT OAuth interaction require that environment. Protocol/OAuth behavior is tested in isolation; these limits must not be represented as completed end-to-end verification.

## Phone diagnostics and updates

Settings shows account, installed version, last successful synchronization, registration/sync errors and Sync now. New installations register automatically after login/on start; cloud entitlement is decided by the server, not cached local billing state. AlarmScheduler durably records successful scheduling/cancellation, fallback and failures in a dedicated private preferences ledger (Room schema stays 9). Worker uploads version-bound reports in batches; expired/missing/outdated evidence never counts as exact scheduled. AI receipts remain separate. Android WorkManager timing and future ringing are not guaranteed by a report.

Settings → App updates checks the public beta metadata endpoint, downloads a newer compatible APK, verifies package/version/minSdk/checksum/signer and opens Android installation confirmation. Users must allow this installation source the first time. The official source is GitHub Releases. The historical v1.0.0-beta Debug APK uses a different certificate from the current local debug build, so it cannot be overwritten with the current APK. Never uninstall to bypass this; recover the original key or agree on a data-preserving migration separately. There is currently no published release with verified update metadata, and release signing secrets are absent. Missing signing material does not justify publishing debug/unsigned APKs as verified updates.
