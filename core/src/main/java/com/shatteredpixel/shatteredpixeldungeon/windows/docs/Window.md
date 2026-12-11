# Windows — Window explainer

A [`Window`](../../ui/Window.java) is a modal panel on the pixel scene: chrome, a blocker, and a back-key dismiss. The classes in this directory are the panels the player opens. They are not actors and they do not take turns.

What this parent is, versus lookalikes in other modules:

| This | Not this |
| ---- | -------- |
| A modal panel on the current scene | A full screen ([`PixelScene`](../../scenes/PixelScene.java)) |
| Layout of buttons and text | The HTTP client ([`EchoClient`](../../heroechoes/online/EchoClient.java)) |

## Lifecycle

How a window is shown and dismissed:

```mermaid
sequenceDiagram
  participant UI as Scene
  participant P as Window
  UI->>P: show or add
  Note over P: blocker eats taps outside
  P->>P: onBackPressed / hide
  P->>P: destroy
```

## Verbs

How other code starts, extends, or strips this parent:

| Call | If already present | Effect |
| ---- | ------------------ | ------ |
| [`resize`](../../ui/Window.java) | n/a | sets the chrome size |
| [`hide`](../../ui/Window.java) | n/a | dismisses the panel |
| [`onBackPressed`](../../ui/Window.java) | n/a | default is hide |

## Kinds

How children specialize the parent (name one child; do not spec it):

| If it… | Kind | e.g. |
| ------ | ---- | ---- |
| Offers a short list of buttons | [`WndOptions`](../WndOptions.java) | [`WndDungeonMode`](../WndDungeonMode.java) Solo, Ranked, Private Dungeon |
| Is the Private Dungeon list and screens | [`WndPrivateDungeons`](../WndPrivateDungeons.java) | create, join, Sealed and Unsealed, Dungeon Master settings |
| Is the fight Leaderboard for one Private Dungeon | [`WndPrivateLeaderboard`](../WndPrivateLeaderboard.java) | same rows as Ranked, no honorable mentions |

## Integrations

Which other modules talk to this parent, and in which direction:

| Module | Direction | Parent hook |
| ------ | --------- | ----------- |
| [`scenes`](../../scenes) | hosts | [`GameScene.show`](../../scenes/GameScene.java) |
| [`ui`](../../ui) | is-a | [`Window`](../../ui/Window.java) chrome and buttons |
| [`heroechoes`](../../heroechoes) | queries | Private Dungeon windows call the client, then [`hide`](../../ui/Window.java) |
| [`messages`](../../messages) | renders | `Messages.get` keys under `windows.` |

Same map as the table:

```mermaid
flowchart LR
  GameScene --> Window
  Window --> WndOptions
  WndPrivateDungeons --> PrivateDungeonClient
```

## Player vs code

| Player sees | Code |
| ----------- | ---- |
| A dark panel and bevelled buttons | [`Window`](../../ui/Window.java) chrome, [`RedButton`](../../ui/RedButton.java) |
| Private Dungeon disabled when the server is down | [`WndDungeonMode`](../WndDungeonMode.java) uses the same probe as Ranked |
| Back dismisses the panel | [`onBackPressed`](../../ui/Window.java) |

## Change safety

- Do not reassign [`Dungeon.hero`](../../Dungeon.java) to draw another player's kit inside a window.
- Network calls leave the render thread. Show the next window from `Game.runOnRenderThread`.
- Solo and Ranked options stay index 0 and 1. Private Dungeon is the added option.
