# Boomerang Australia (refactored)

Requires JDK 17 or newer (https://adoptium.net). Source in `src/main/java/boomerang`, tests in `src/test/java/boomerang`.

## Compile and run

```
javac -d out src/main/java/boomerang/*.java
```

Server (first human plays in the server's terminal, the other humans connect remotely, bots fill the rest;
humans + bots must be 2-4):

```
java -cp out boomerang.Main 2 1        # 2 humans + 1 bot; waits for 1 remote client on port 2048
java -cp out boomerang.Main 0 3        # 3 bots only; prints the result
```

Client (start after the server is waiting):

```
java -cp out boomerang.Main 127.0.0.1
```

Type the letter of a card (e.g. `C`, `*`, `-`) to draft it, and `Y`/`N` for activity questions.

## Run the unit tests

Option A - Maven (installs JUnit automatically): `mvn test`

Option B - without Maven, download `junit-platform-console-standalone-<version>.jar` from
https://central.sonatype.com/artifact/org.junit.platform/junit-platform-console-standalone (or `apt install junit5`):

```
javac -d out -cp junit-platform-console-standalone.jar src/main/java/boomerang/*.java src/test/java/boomerang/*.java
java -jar junit-platform-console-standalone.jar -cp out --scan-classpath out
```

The output ends with "tests successful / tests failed". Tests live in a separate source tree and only use public/package API,
so they do not affect the game code. Test doubles: `MockClient` (scripted or auto-playing IClient) and `MockServer`.

## Classes

| Class | Responsibility |
|---|---|
| `Game` (abstract) | Round loop, dealing, simultaneous drafting, hand passing (`getPassTargetIndex`), winner selection. |
| `BoomerangAustralia` | The 28 cards, region bonuses, all scoring rules of requirement 10. |
| `Player` | Hand, draft, `ScoreSheet`, `IClient`. No rules. |
| `Card` | Immutable card data. `CardFormatter` renders cards as text. |
| `ScoreSheet` | Score totals, visited sites, scored activities. |
| `IClient` / `IServer` | Messaging with one participant / lobby handling. |
| `SocketClient`, `SocketServer` | TCP implementations. Protocol: UTF strings; `INPUT_REQUEST` asks the remote for a line, `GAME_OVER` ends it. |
| `ConsoleClient`, `BotClient` | Local terminal participant, computer participant. |
| `GameClient` | The program a remote human runs. |
| `Main` | Parses arguments and wires everything together. |

## Adding things later

* **Alternating pass direction (req. 13):** override `Game.getPassTargetIndex` (see test `req13_passingDirectionCanBeChangedBySubclassing`).
* **New edition (req. 14):** subclass `Game`, implement `createDeck`, `awardRoundBonuses`, `calculateRoundScore`.
* **New network technology:** implement `IServer` and `IClient`.

## Bugs in the original code that were fixed

* Collections were scored per item count (x2) instead of by item value (1/2/3/5) with the 1-7 doubling rule.
* Animals only scored when a pair was exactly 2 cards (3 or 4 of a kind scored nothing / not all pairs).
* The tie-break by Throw & Catch points was missing, and `finalScore` was overwritten each round.
* Region completion was checked before the Catch card was added, so the 7th card never counted.
* Region name typos ("Wester Australia", "New South Whales") broke the Western Australia bonus.
* Bots could crash on `nextInt(hand.size()-1)`; activity order depended on `HashMap` order; invalid input was silently ignored.
* Requirement 1 was only checked in the constructor argument parsing, which could not be tested.
