# Boomerang (refactor, slice 1)

Requires JDK 21+.

## Run the tests
- Maven:  `mvn test`
- No Maven: `./build.sh test`  (set `JUNIT_JAR` to a junit-platform-console-standalone jar if not at /usr/share/java)

## Play
Via `./build.sh run <mode> ...` (or `java -cp out/main boomerang.Main <mode> ...` after compiling):

| Mode | Example | What it does |
|---|---|---|
| `bots [players] [seed]` | `./build.sh run bots 3 42` | all-bot game, reproducible with a seed |
| `solo [players] [seed]` | `./build.sh run solo 3` | you (console) against bots |
| `server [port] [humans] [total] [seed]` | `./build.sh run server 5000 2 4` | host; waits for `humans` clients, bots fill the rest |
| `client [host] [port]` | `./build.sh run client 127.0.0.1 5000` | join a server from the console |

Start the server first, then the clients. The server does not host a player.

## Guidelines
See `docs/CODING_GUIDELINES.md`. The layering and testing rules are enforced by `ArchitectureTest`.

## Layout
- `model`    Card, Symbol, Region, PlayerSheet (pure state)
- `edition`  EditionDefinition + `australia/AustraliaEdition` (add Europe/USA here)
- `scoring`  ScoringRule, ChoiceScoringRule, GameBonus, TieBreaker + reusable rules, RoundScorer
- `rules`    PassingStrategy (LeftOnly, Alternating), Dealer, Shuffler
- `event`    GameEvent, GameListener, Standings
- `player`   PlayerController, PlayerView, BotController
- `network`  Transport (Tcp / InMemory), Message + MessageCodec, RemoteController, GameServer, GameClient
- `core`     GameEngine, Round, GameEvent, Standings
- `ui`       ConsoleController, ConsoleListener, formatters

Europe/USA editions are intentionally not implemented; they would be new `EditionDefinition`s.
