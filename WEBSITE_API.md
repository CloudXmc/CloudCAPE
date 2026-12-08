# Website Integration Contract

The upload website is deployed separately and must use HTTPS. The game server is the authority for which designs become visible. Uploaded files remain private until approved; clients never fetch files directly from the website.

## Responsibilities

- The website authenticates the player and validates uploaded cape/elytra PNGs as 64x32 images within the configured byte limit.
- The website stores the uploader UUID, display name, review status, file hashes, and immutable file versions.
- A moderator approves or rejects each upload. Only approved designs are sent to a game server.
- The game server polls for approved changes and downloads textures over HTTPS on an async worker, verifies SHA-256 and image dimensions, then publishes the new catalogue to clients.
- Clients receive textures from their current game server only, and only after reporting that the assigned player is within 64 blocks.

## Proposed API

All requests use `Authorization: Bearer <server-token>` and JSON with UTF-8 encoding. Tokens are unique per game server, rotatable, and must never be sent to clients.

`GET /api/v1/servers/{serverId}/cape-changes?cursor={cursor}` returns an ordered change page:

```json
{
  "nextCursor": "opaque-cursor",
  "changes": [
    {
      "capeId": "blue_cat",
      "revision": 3,
      "status": "approved",
      "name": "Blue Cat",
      "ownerUuid": "00000000-0000-0000-0000-000000000000",
      "cape": { "url": "https://site.example/files/blue_cat/3/cape.png", "sha256": "64-lowercase-hex" },
      "elytra": null
    }
  ]
}
```

Removed or rejected entries use `status: "removed"` and omit texture URLs. A paired elytra entry has the same shape as `cape`; it is `null` for cape-only designs. The game server downloads each referenced file with short connect/read timeouts, enforces the configured byte limit before decoding, and verifies the digest before making it visible.

Responses should be capped at 100 changes and use stable opaque cursors. The game server persists the cursor only after applying a complete page. Replaying a page must be harmless, keyed by `(capeId, revision)`. A `429` response honors `Retry-After`; transient network failures retain the old catalogue and retry with backoff. A `401` is reported as an invalid server token without exposing the token in logs.

## Upload Website Entry

The client opens the static/configured HTTPS upload URL. The site should require the player to sign in and confirm the Minecraft UUID before upload. Avoid embedding reusable server credentials or long-lived player tokens in a URL. A later ticket-based flow can replace the static URL: the game server requests a short-lived, single-use upload ticket over its authenticated API, and the client opens the returned HTTPS URL.

## Current implementation status

The game plugin currently supports the configured HTTPS upload URL and client-side launch. Polling, ticket creation, moderation, and the API endpoints above are the next integration stage; they are documented here so the website can be implemented against a stable contract.
