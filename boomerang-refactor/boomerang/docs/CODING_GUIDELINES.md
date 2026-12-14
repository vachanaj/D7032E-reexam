# Coding and testing guidelines

These exist so that future changes (new editions, optional rules, a new network protocol) can be
made safely. The rules marked **[enforced]** are checked by `ArchitectureTest`; a change that breaks
them fails the build.

## 1. Layering **[enforced]**
Dependencies point inward and never form cycles.

| Package | May depend on |
|---|---|
| `model`, `exception` | nothing |
| `event`, `scoring`, `rules`, `edition`, `player` | `model` plus the entries below |
| `edition` | `scoring` |
| `player` | `event` |
| `rules` | `exception` |
| `core` | everything above (it is the engine) |
| `ui`, `network` | `player`, `event`, ... never the other way round |
| `Main` | everything (composition root) |

The game-logic packages (`model`, `event`, `scoring`, `rules`, `edition`, `player`, `core`) must not
use sockets, streams, `Scanner` or `System.in/out`. Anything that talks to the outside world lives in
`ui` or `network` behind an interface (`PlayerController`, `Transport`, `GameListener`).

## 2. Testability rules
1. **Inject, never create:** randomness comes from an injected `Random`/`Shuffler`; time and I/O are
   never read inside game logic **[enforced]**. A game with the same seed must give the same result.
2. **Rules are pure:** a `ScoringRule` reads a `RoundContext` and a `PlayerSheet` and returns points.
   It does not mutate state or print. State changes happen in `RoundScorer`/the engine.
3. **One test per rule, using the rulebook's own examples** (Scott's 12, Rachel's 9, ...). Add a
   boundary case (e.g. total 7 and 8) and a "nothing to score" case.
4. **Every rule, strategy, bonus, tie-breaker, controller and edition class must be mentioned in a
   test** **[enforced]**. A new class without a test fails the build.
5. **Name tests after requirements:** `reqNN_description` (see `AustraliaScoringTest`), so coverage of
   the requirement list is visible at a glance.
6. **Fix a bug test-first:** write the failing test (a regression test), then fix.
7. **Network code is tested without sockets first** (`InMemoryTransport`), then once over real TCP on
   an ephemeral port (`new ServerSocket(0)`). Every message type needs a codec round-trip test.

## 3. Checklists for common changes
**New edition** (Europe, USA)
1. Add `edition/<name>/<Name>Edition implements EditionDefinition` (deck, regions, rules, bonuses, tie-breaker).
2. Reuse existing rules by parameterising them; add a new rule class only for genuinely new mechanics.
3. Add `<Name>EditionTest`: 28 unique cards, region sizes, one test per scoring rule with the
   rulebook example, one tie-break test, and a seeded full game for 2, 3 and 4 players.
4. Register it in `Main`. Do **not** edit `GameEngine`; if you feel you must, the abstraction is wrong - discuss first.

**New scoring rule:** implement `ScoringRule` (mandatory) or `ChoiceScoringRule` (optional, player-chosen)
or `GameBonus` (depends on other players); unit-test it directly on hand-built `RoundContext`s.

**New optional rule** (e.g. alternating pass direction): implement the relevant strategy interface
(`PassingStrategy`), test it in isolation, then select it in `Main`/`GameServer`.

**New network protocol:** implement `Transport` (and a codec if needed); `core` must not change.

## 4. Style
- Java 21, 4-space indent, no wildcard imports, one top-level type per file.
- Records for immutable data; `final` classes unless designed for extension.
- Every public type has a Javadoc sentence saying *why* it exists, not what the code does.
- Exceptions: `GameRuleException` for rule violations, `NetworkException` for transport/protocol
  failures, `IllegalArgumentException` for bad configuration. Never swallow an exception silently.
- Names follow the rulebook vocabulary (Throw, Catch, site, region) so rules and code read alike.

## 5. Definition of done
`mvn test` (or `./build.sh test`) is green; new behaviour has a test; the class diagram in the report
still matches the code; no new warnings.
