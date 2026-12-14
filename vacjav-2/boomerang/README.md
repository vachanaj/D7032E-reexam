# Boomerang (refactor, slice 1)

Requires JDK 21+.

## Run the tests
- Maven: `mvn test`

## Play
Compile with Maven (`mvn compile`) and run `boomerang.Main` from the project root using `target\classes` on Windows (or `target/classes` on Linux/macOS):

| Mode | Example (`target\classes`) | What it does |
|---|---|---|
| `bots [players] [seed]` | `java -cp target\classes boomerang.Main bots 3 42` | all-bot game, reproducible with a seed |
| `solo [players] [seed]` | `java -cp target\classes boomerang.Main solo 3` | you (console) against bots |
| `server [port] [humans] [total] [seed]` | `java -cp target\classes boomerang.Main server 5000 2 4` | host; waits for `humans` clients, bots fill the rest |
| `client [host] [port]` | `java -cp target\classes boomerang.Main client 127.0.0.1 5000` | join a server from the console |

If you run from outside the project folder, pass the full path to `classes` (for example, `java -cp C:\Vachana\code\D7032E\D7032E-reexam\vacjav-2\boomerang\target\classes boomerang.Main solo 3`).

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

Europe/USA editions are intentionally not implemented; they would be new `EditionDefinition`s.[cite: 1, 2]