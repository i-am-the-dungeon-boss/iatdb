# Online — EchoClient explainer

[`EchoClient`](../EchoClient.java) is the HTTP client for the Hero Echoes backend: device and store sign-in, echo fetch and upload, and the leaderboard. Ranked calls omit `private_dungeon_id`. A Private Dungeon id on the same routes is members-only and never touches the Ranked pool.

What this parent is, versus lookalikes in other modules:

| This | Not this |
| ---- | -------- |
| One transport and the route paths | The local session file ([`EchoPlayerSession`](../EchoPlayerSession.java)) |
| Ranked and Private Dungeon wire calls | The dungeon screen ([`WndPrivateDungeon`](../../../windows/WndPrivateDungeon.java)) |

## Lifecycle

How a call is signed, sent, and applied:

```mermaid
sequenceDiagram
  participant UI as Auth gate / fight
  participant P as EchoClient
  participant S as EchoPlayerSession
  UI->>P: authenticate or fetch
  P->>S: JWT and device id
  P->>P: HTTP
  P->>S: apply session on 200 or 201
```

## Verbs

How other code starts, extends, or strips this parent:

| Call | If already present | Effect |
| ---- | ------------------ | ------ |
| [`authenticateDevice`](../EchoClient.java) | a player for that device | refreshes the JWT; unknown device is `player_gone` |
| [`authenticatePlatform`](../EchoClient.java) | a JWT on this install | Play or Steam links onto that player |
| [`issueLinkCode`](../EchoClient.java) | an older code | replaces it; eight characters, fifteen minutes |
| [`fetchEcho`](../EchoClient.java) | `private_dungeon_id` set | authenticated Hall read; `404` is an empty Hall |
| [`uploadEcho`](../EchoClient.java) / [`postLeaderboardResult`](../EchoClient.java) | Private Dungeon mode | body includes that dungeon's id |

## Kinds

How children specialize the parent (name one child; do not spec it):

| If it… | Kind | e.g. |
| ------ | ---- | ---- |
| Signs in with a store | [`PlatformSignIn`](../PlatformSignIn.java) | Play Games server auth code, Steam web ticket |
| Is a second store on the same account | [`LinkCode`](../LinkCode.java) | shown on one platform, typed on the other |
| Is a failed response | [`ApiFailure`](../ApiFailure.java) | `auth_link_conflict` does not clear the device session |

## Integrations

Which other modules talk to this parent, and in which direction:

| Module | Direction | Parent hook |
| ------ | --------- | ----------- |
| [`EchoPlayerAuth`](../EchoPlayerAuth.java) | applies | silent store link on launch, then device auth if the store is absent |
| [`CompositeEchoLookup`](../CompositeEchoLookup.java) | queries | Private Dungeon fetch never falls through to Ranked |
| [`privatedungeon`](../../privatedungeon) | queries | [`PrivateDungeonClient`](../../privatedungeon/PrivateDungeonClient.java) for membership and the Master Key |
| [`EchoPlayerSession`](../EchoPlayerSession.java) | persists | `master_key` and `auth_links` |

Same map as the table:

```mermaid
flowchart LR
  EchoPlayerAuth --> EchoClient
  CompositeEchoLookup --> EchoClient
  EchoClient --> EchoPlayerSession
  PrivateDungeonClient --> EchoPlayerSession
```

## Player vs code

| Player sees | Code |
| ----------- | ---- |
| No store dialog when Play or Steam is already signed in | [`requestSilentCredential`](../PlatformSignIn.java) |
| A username prompt only for a brand-new store identity | `422` username required |
| "Already linked" and no merge | `409` `auth_link_conflict` |
| Device sign-in when the store is missing or declined | [`EchoPlayerAuth.ensureSession`](../EchoPlayerAuth.java) |

## Change safety

- A Ranked fetch must stay public: no API key, no JWT, no `private_dungeon_id`.
- Do not clear the device session when a store link conflicts or the player declines.
- Do not copy the Play or Steam display name. A new identity still chooses a username.
- An empty Hall is `404`, the same body Ranked uses for no echo. That is the stock boss, not a crash.
