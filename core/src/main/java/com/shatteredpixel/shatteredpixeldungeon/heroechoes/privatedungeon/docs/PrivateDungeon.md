# Private Dungeon — PrivateDungeon explainer

A [`PrivateDungeon`](../PrivateDungeon.java) is one membership the signed-in player holds: name, Sealed or Unsealed, Challenger count, Summons Link, and whether they are the Dungeon Master. It is not a level and not a save file.

What this parent is, versus lookalikes in other modules:

| This | Not this |
| ---- | -------- |
| The server's membership row for one group | A dungeon floor ([`Level`](../../../levels/Level.java)) or the village |
| The id that keys the one local save | Solo or Ranked saves ([`GamesInProgress`](../../../GamesInProgress.java)) |

## Lifecycle

How a Private Dungeon is joined, played, and left:

```mermaid
sequenceDiagram
  participant UI as Dungeon mouth
  participant P as PrivateDungeon
  participant Run as PrivateDungeonRun
  participant Hall as EchoClient
  UI->>P: list / create / join
  P->>Run: select(id) then one save slot
  Run->>Hall: fetch and upload with private_dungeon_id
  Note over P,Run: Sealed blocks Start Run
  UI->>P: leave, kick, or transfer
```

## Verbs

How other code starts, extends, or strips this parent:

| Call | If already present | Effect |
| ---- | ------------------ | ------ |
| [`PrivateDungeonClient.list`](../PrivateDungeonClient.java) | n/a | memberships, newest first |
| [`PrivateDungeonClient.create`](../PrivateDungeonClient.java) | n/a | free dungeon; Unsealed immediately when the account has the Master Key |
| [`PrivateDungeonClient.preview`](../PrivateDungeonClient.java) / [`join`](../PrivateDungeonClient.java) | already a member | preview shows the flag; join returns the row and does not change the count |
| [`PrivateDungeonClient.leave`](../PrivateDungeonClient.java) | Dungeon Master | requires a successor; the only player cannot leave |
| [`PrivateDungeonRules.runAction`](../PrivateDungeonRules.java) | a save for this id | Continue replaces Start; Sealed stays locked |

## Kinds

How children specialize the parent (name one child; do not spec it):

| If it… | Kind | e.g. |
| ------ | ---- | ---- |
| Is the row you already belong to | [`PrivateDungeon`](../PrivateDungeon.java) | list and the dungeon screen |
| Is a code you have not joined | [`DungeonPreview`](../DungeonPreview.java) | Summons Link or Dungeon Code |
| Is someone in the Hall of Echoes | [`Challenger`](../Challenger.java) | depth chips 5, 10, 15, 20, 25 |
| Is the paid entitlement | [`MasterKeyOffer`](../MasterKeyOffer.java) | price and store product ids from the server |

## Integrations

Which other modules talk to this parent, and in which direction:

| Module | Direction | Parent hook |
| ------ | --------- | ----------- |
| [`windows`](../../../windows) | renders | [`WndPrivateDungeons`](../../../windows/WndPrivateDungeons.java), [`WndPrivateDungeon`](../../../windows/WndPrivateDungeon.java) |
| [`heroechoes/online`](../../online) | queries | [`EchoClient.fetchEcho`](../../online/EchoClient.java) with `private_dungeon_id` |
| [`GamesInProgress`](../../../GamesInProgress.java) | persists | [`PrivateDungeonRun`](../PrivateDungeonRun.java) folder `game1-pd-{id}` |
| [`village`](../../../village) | applies | [`VillageGateway.beginPrivateDungeonRun`](../../../village/VillageGateway.java) |

Same map as the table:

```mermaid
flowchart LR
  windows --> PrivateDungeon
  PrivateDungeon --> PrivateDungeonRun
  PrivateDungeonRun --> EchoClient
  VillageGateway --> PrivateDungeonRun
```

## Player vs code

| Player sees | Code |
| ----------- | ---- |
| Solo, Ranked, or Private Dungeon at the dungeon mouth | [`WndDungeonMode`](../../../windows/WndDungeonMode.java) |
| Sealed, with "n/4 joined", Start Run locked | [`PrivateDungeonRules.sealedProgress`](../PrivateDungeonRules.java) |
| Continue Run when this dungeon has a save | [`PrivateDungeonRun.hasSave`](../PrivateDungeonRun.java) |
| Stock boss when the Hall is empty | echo fetch `404` stays [`NOT_FOUND`](../../online/EchoLookupOutcome.java) |
| Key Seat when five players are already in and this account has no Master Key | preview `join_requires_master_key` |

## Change safety

- Do not point a Private Dungeon save at the Solo or Ranked folder. The suffix is the dungeon id.
- Do not omit `private_dungeon_id` on a Private Dungeon upload. That would write into Ranked.
- Do not treat an empty Hall as an error. `404` is the stock boss.
- Product ids and the price string come from `GET /v1/entitlements/master-key`. Do not hard-code them.
- A Dungeon Master who is the only Challenger cannot leave. That case stays out of scope.
