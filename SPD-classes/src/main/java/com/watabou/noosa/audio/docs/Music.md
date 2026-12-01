# [`audio`](..) — [`Music`](../Music.java) explainer

[`Music`](../Music.java) is the one streamed soundtrack (`INSTANCE`). [`Game`](../../Game.java) ticks it every frame. Sound effects are [`Sample`](../Sample.java), a separate mixer.

What this parent is, versus lookalikes in other modules:

| This | Not this |
| ---- | -------- |
| One looping or queued music stream | Overlapping sound effects ([`Sample`](../Sample.java)) |
| On/off via `enable` | Mute-by-`pause`. [`BlacksmithSprite`](../../../../../../../../../core/src/main/java/com/shatteredpixel/shatteredpixeldungeon/sprites/BlacksmithSprite.java) plays its forge hit only while `paused()` is false |

## Lifecycle

How a track starts, stays on the frame clock, and ends:

```mermaid
sequenceDiagram
  participant Src as Scene / level / boss
  participant P as Music
  participant Host as Game
  Src->>P: play / playTracks
  Note over P: no-op and stop when disabled
  P->>P: libGDX Music player
  Host->>P: update (fade)
  P->>P: pause / resume / end / enable(false) stops
```

## Verbs

How other code starts or strips the stream:

| Call | If already present | Effect |
| ---- | ------------------ | ------ |
| `play` | same asset and playing | keeps it, sets volume |
| `play` | something else, and enabled | replaces the player |
| `play` / `playTracks` | disabled | `stop`, then return |
| `playTracks` | same list and playing | keeps it |
| `fadeOut` | a fade already running | retimes it, then runs the callback |
| `pause` | a player | sets `paused` and pauses the player |
| `resume` | disabled, or no player | clears `paused` and does not play |
| `enable(false)` | playing or paused | `stop` (dispose the player) |
| `enable(true)` | not playing | restarts `trackList` or `lastPlayed` |
| `end` | any | clears the queue and `stop` |

## Kinds

[`Music`](../Music.java) is one enum. It does not have subtypes.

| If it… | Kind | e.g. |
| ------ | ---- | ---- |
| Streams one soundtrack | [`Music`](../Music.java) | `INSTANCE` |
| Plays a short effect | [`Sample`](../Sample.java) | not music |

## Integrations

Which other modules talk to this parent, and in which direction:

| Module | Direction | Parent hook |
| ------ | --------- | ----------- |
| [`Game`](../../Game.java) | hosts | `update` each frame; `stop` on destroy |
| [`scenes`](../../../../../../../../../core/src/main/java/com/shatteredpixel/shatteredpixeldungeon/scenes) | applies | `playTracks` for title, surface, journal, rankings |
| [`levels`](../../../../../../../../../core/src/main/java/com/shatteredpixel/shatteredpixeldungeon/levels) | applies | `play` / `playTracks` / `fadeOut` / `end` per region and boss floor |
| [`actors.mobs`](../../../../../../../../../core/src/main/java/com/shatteredpixel/shatteredpixeldungeon/actors/mobs) | applies | boss finale `fadeOut` then `play` |
| [`SPDSettings`](../../../../../../../../../core/src/main/java/com/shatteredpixel/shatteredpixeldungeon/SPDSettings.java) | applies | `music()` is always false; `music(boolean)` calls `enable(false)` |
| [`ShatteredPixelDungeon`](../../../../../../../../../core/src/main/java/com/shatteredpixel/shatteredpixeldungeon/ShatteredPixelDungeon.java) | applies | startup `enable(false)` |
| [`sprites`](../../../../../../../../../core/src/main/java/com/shatteredpixel/shatteredpixeldungeon/sprites) | queries | forge SFX checks `paused()` |

Same map as the table:

```mermaid
flowchart LR
  subgraph apply [Apply]
    Scenes
    Levels
    Mobs
    Settings
  end
  subgraph host [Host]
    Game
  end
  Scenes --> P[Music]
  Levels --> P
  Mobs --> P
  Settings --> P
  Game --> P
```

## Player vs code

What the player hears versus the parent method that produces it:

| Player | Parent API |
| ------ | ---------- |
| No music, on any screen | `enable(false)` at startup; `play` / `playTracks` then `stop` and return |
| Sound effects still play | [`Sample`](../Sample.java), not `Music` |
| No control to turn music on | settings audio tab has SFX volume and mute only |
| Focus or background does not start music | `enable(false)` disposes the player; `resume` does not play while disabled |

## Change without surprises

- [ ] `enable(false)` must `stop()` even when the player is only paused. A paused libGDX player is resumed by the platform backend and by `resume()`, and neither checks `enabled`.
- [ ] Do not mute music with `pause()`. That sets `paused()`, and the blacksmith forge sound stays silent until `resume()`.
- [ ] Leave [`Sample`](../Sample.java) on its own `enable` / `volume`. Music prefs (`KEY_MUSIC`, `KEY_MUSIC_VOL`, `KEY_MUSIC_BG`) are not read.
- [ ] Scenes and bosses may keep calling `play` / `playTracks`. Those calls must stay no-ops while disabled.
