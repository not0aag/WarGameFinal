# WAR: Grand Tournament

```
 ██╗    ██╗ █████╗ ██████╗
 ██║    ██║██╔══██╗██╔══██╗
 ██║ █╗ ██║███████║██████╔╝
 ██║███╗██║██╔══██║██╔══██╗
 ╚███╔███╔╝██║  ██║██║  ██║
  ╚══╝╚══╝ ╚═╝  ╚═╝╚═╝  ╚═╝
        GRAND TOURNAMENT
```

A showcase Java 17 card game built from the original `WarCardFinal1` classroom project.
The table still deals a 52-card deck and flips for the high card, but the engine now
keeps every card, ends every match, and supports people, AI personalities, campaigns,
brackets, and a statistics lab.

## Features

- **Classic War** with recursive wars: a tied war carries the pile forward instead of discarding it
- **Low-card safety**: a short hand never throws, never drops cards, and can play its last card face up
- **Always finishes**: configurable round cap plus loop detection, then a card-count tie-break
- **Interactive play** for a human, three AI personalities (Steady, Gambler, Strategist), and AI-vs-AI spectator mode
- **Modes**: Quick Match, Campaign ladder, 4/8/16 Tournament, Simulation Lab, Replay
- **Variants**: War Commander (Scout / Swap / Shield), Melee War (3–6 players), Double War, Speed War
- **Terminal UI** with ANSI color, Unicode card faces, progress bars, and a `NO_COLOR` / `--no-color` plain-text fallback
- **Optional Swing table** with Java2D cards, Next Round / Auto / Speed
- **Saved stats and achievements** in `~/.war-grand-tournament/stats.json`
- **JUnit 5** suite, JaCoCo report, and GitHub Actions CI on Java 17 and 21

## Requirements

- JDK 17 or newer
- The included Gradle wrapper (`./gradlew`)

## Build, run, test

```bash
./gradlew build
./gradlew test
./gradlew run
./gradlew run --args="--help"
./gradlew run --args="--simulate 200 --seed 42 --no-color"
./gradlew run --args="--gui"
./gradlew run --args="--demo --seed 7 --no-color"
```

The application JAR is written to `build/libs/war-grand-tournament-2.0.0.jar`:

```bash
java -jar build/libs/war-grand-tournament-2.0.0.jar --simulate 50 --seed 1
```

### CLI options

| Flag | Meaning |
| --- | --- |
| `--players A,B[,C]` | Seat names. First seat is human unless `--demo` / `--simulate` |
| `--seed N` | Deterministic shuffle |
| `--max-rounds N` | Tie-break after N rounds (default 10,000) |
| `--variant NAME` | `classic`, `commander`, `melee`, `double`, `speed` |
| `--ai NAME` | `steady`, `gambler`, `strategist` |
| `--simulate N` | Run N AI games and print statistics |
| `--no-color` | Plain-text output |
| `--gui` | Swing table |
| `--stats` | Print lifetime stats and exit |
| `--demo` | Original Aditya vs Alen auto-match |
| `-h`, `--help` | Help |

During a paced match: **Enter** plays the next round, **a** auto-plays, **q** leaves.

## How a match looks

Plain-text capture from `./gradlew run --args="--players Aditya,Alen --seed 7 --max-rounds 6 --no-color"`:

```
War — Classic War
Two players, ace high, three face-down cards on a war.
Deck: 52 cards

Round 1
  Aditya           ██████████░░░░░░░░░░ 26
  Alen             ██████████░░░░░░░░░░ 26
┌─────────┐ ┌─────────┐
│A        │ │J        │
│         │ │         │
│    S    │ │    S    │
│         │ │         │
│        A│ │        J│
└─────────┘ └─────────┘
Aditya      Alen
Aditya takes 2 cards.
```

Simulation lab (`--simulate 40 --seed 42 --no-color`):

```
Simulation report
Games: 40   Seed: 42
Rounds  avg 238.7   median 155   min 32   max 1170
Draws: 0
Card conservation: held in every game
Wins by player:
  Aditya: 16
  Alen: 24
Wins by starting seat:
  seat-1: 16
  seat-2: 24
Round-length histogram:
   32-173   | ######################## 21
  174-315   | ############# 11
  316-457   | # 1
  458-599   | ###### 5
  600-741   | # 1
  742-883   |  0
  884-1025  |  0
 1026-1170  | # 1
```

On a color TTY the same table uses suit symbols (`♠ ♥ ♦ ♣`), red faces for hearts and diamonds, and a `WAR!` banner.

## Rules

### Classic War

1. The deck is shuffled and dealt round-robin.
2. Each player flips the top card. Higher rank wins both cards and places them under the hand.
3. Equal ranks start a **war**: each player lays three cards face down and one face up.
4. If the face-up war cards also tie, another war begins and the pile carries forward.
5. The match ends when one player holds every card.

Aces are high by default. Won cards are shuffled before they go under the winner's hand, which keeps long cycles from forming. If a match still reaches the round cap or repeats a previous table state, the larger hand wins.

### Low cards

If a player cannot cover a full war, the default rule is **last card face up**: they commit what they can and flip their last card. Alternative policies (`lose immediately`, `all-in`) live on `WarRules`. Cards are never discarded.

### War Commander

Before each battle a commander may spend a limited charge:

- **Scout** — peek at the opponent's upcoming card
- **Swap** — move a stronger card from the top five into the lead
- **Shield** — if you would lose this battle, every committed card returns to its owner

Steady AI rarely spends charges. Gambler spends early. Strategist scouts, swaps off weak cards, and saves Shield.

### Other variants

- **Speed War** — wars use one face-down card
- **Double War** — each player commits two cards; the higher sum wins
- **Melee War** — three to six players; anyone tied for the high card fights a multi-way war

## Modes

- **Quick Match** — you versus an AI personality, or a melee table
- **Spectator** — AI versus AI with automatic pacing
- **Campaign** — five opponents, from Riley the Recruit to Alen, Grand Marshal. A win unlocks the next rung
- **Tournament** — 4, 8, or 16 seats, optional human entrant, single elimination
- **Simulation Lab** — N seeded games, win rates by seat, round histogram
- **Replay** — the last match log is written under `~/.war-grand-tournament/replays/`

## Architecture

The original types remain the spine of the design: `Games`, `Player`, `Card`, `GroupOfCards`, `WarPlayer`, `WarGame`, `Admin`, and `Main`. They now live in a standard layout:

```
src/main/java/com/alen/war/
  Main.java, Admin.java
  model/     Suit, Rank, Card, GroupOfCards, Player, WarPlayer, WarCard, Games
  engine/    WarGame, WarRules, WarEvent, Variant, Ability
  control/   PlayerController, AiController, personalities
  mode/      Campaign, Tournament, SimulationRunner, ReplayStore
  ui/        TerminalApp, CardArt, Ansi, SwingWarGui
  stats/     StatsStore, achievements
  cli/       CliOptions
src/test/java/com/alen/war/
```

`WarGame` is pure logic. It emits events (`RoundStarted`, `CardsPlayed`, `WarDeclared`, `RoundWon`, `GameOver`) so the terminal UI, Swing table, stats, replay log, and tests share one engine. `WarCard` is no longer an empty subclass: it records a committed card, its owner, and whether it is face up.

Shuffles take an injectable `Random`, so a seed reproduces a deal, a simulation, and a test.

## Tests

```bash
./gradlew test
./gradlew jacocoTestReport
```

The suite checks:

- 52 unique cards and deterministic seeded shuffles
- J/Q/K/A labels and ace-high / ace-low comparison
- Round winners, recursive tied wars, and pile conservation
- Short hands and empty hands during a war
- Termination under the round cap
- 52-card uniqueness after every classic round
- Melee, Double War, Speed War, and War Commander matches
- Seeded simulation reproducibility
- Stats JSON round-trip
- CLI flag parsing

CI (`.github/workflows/ci.yml`) builds and tests on Java 17 and 21 and uploads the HTML test report.

## Bugs fixed from the original upload

- Tied war cards were dropped in an empty `else` branch. Wars now recurse and the pile stays in play.
- `warHand()` returned an empty list when a player had fewer than three cards, then `playCard()` returned `null` and `getRank()` crashed. Face-down draws now take only the cards that exist, and a missing flip is handled by the low-card policy.
- Standard War could loop forever. Matches now have a round cap and a repeated-state detector.
- Ranks printed as `14 of Hearts`. Faces now show `A of Spades` / `A♠`.
- Sources lived at the repo root with no build, tests, README, or CI.

## Credits

Original classroom game by Alen. This Grand Tournament edition keeps that table — Aditya versus Alen still works via `--demo` — and rebuilds it as a complete Java project.

## License

MIT. See [LICENSE](LICENSE).
