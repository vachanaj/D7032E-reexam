package boomerang;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * Executable coding guidelines (see docs/CODING_GUIDELINES.md). These tests fail the build when a
 * change breaks the layering or when a new rule is added without a test, so the guidelines cannot
 * silently rot. They read the source tree, so run them from the project root (mvn test / build.sh do).
 */
class ArchitectureTest {
    private static final Path MAIN = Path.of("src/main/java/boomerang");
    private static final Path TEST = Path.of("src/test/java/boomerang");

    /** package -> the only boomerang packages it may import. Dependencies point inward, with no cycles. */
    private static final Map<String, Set<String>> ALLOWED = Map.of(
            "model", Set.of(),
            "exception", Set.of(),
            "event", Set.of("model"),
            "scoring", Set.of("model"),
            "rules", Set.of("model", "exception"),
            "edition", Set.of("model", "scoring"),
            "player", Set.of("model", "event"),
            "core", Set.of("model", "event", "exception", "scoring", "rules", "player", "edition"),
            "ui", Set.of("model", "event", "player"),
            "network", Set.of("model", "event", "player", "edition", "core", "rules", "ui"));

    /** Packages that make up the game logic: they must never touch sockets, streams or the console. */
    private static final Set<String> PURE = Set.of("model", "event", "scoring", "rules", "edition", "player", "core");

    private static List<Path> sources(Path root) throws IOException {
        try (Stream<Path> s = Files.walk(root)) {
            return s.filter(p -> p.toString().endsWith(".java")).collect(Collectors.toList());
        }
    }

    private static String packageOf(Path file) {
        return MAIN.relativize(file).getName(0).toString();
    }

    @Test
    void packagesOnlyDependOnAllowedPackages() throws IOException {
        Pattern imp = Pattern.compile("^import (?:static )?boomerang\\.([a-z]+)\\.", Pattern.MULTILINE);
        List<String> violations = new ArrayList<>();
        for (Path file : sources(MAIN)) {
            if (MAIN.relativize(file).getNameCount() == 1) {
                continue; // Main.java is the composition root and may use everything
            }
            String pkg = packageOf(file);
            Matcher m = imp.matcher(Files.readString(file));
            while (m.find()) {
                String dep = m.group(1);
                if (!dep.equals(pkg) && !ALLOWED.get(pkg).contains(dep)) {
                    violations.add(file.getFileName() + ": " + pkg + " must not depend on " + dep);
                }
            }
        }
        assertTrue(violations.isEmpty(), "Layering violations:\n" + String.join("\n", violations));
    }

    @Test
    void gameLogicPackagesDoNoIoAndAskForNoSystemResources() throws IOException {
        List<String> banned = List.of("import java.net.", "import java.io.", "java.util.Scanner",
                "System.in", "System.out", "System.err", "Thread.sleep", "System.currentTimeMillis");
        List<String> violations = new ArrayList<>();
        for (Path file : sources(MAIN)) {
            if (MAIN.relativize(file).getNameCount() == 1 || !PURE.contains(packageOf(file))) {
                continue;
            }
            String text = Files.readString(file);
            for (String b : banned) {
                if (text.contains(b)) {
                    violations.add(file.getFileName() + " uses '" + b + "'");
                }
            }
        }
        assertTrue(violations.isEmpty(), "I/O in game logic (inject it instead):\n" + String.join("\n", violations));
    }

    @Test
    void randomnessIsAlwaysInjectedAndSeedable() throws IOException {
        List<String> violations = new ArrayList<>();
        for (Path file : sources(MAIN)) {
            String text = Files.readString(file);
            if (Pattern.compile("new\\s+(java\\.util\\.)?Random\\s*\\(\\s*\\)").matcher(text).find() || text.contains("Math.random")) {
                violations.add(file.getFileName() + " creates unseeded randomness");
            }
            if (text.contains("Collections.shuffle(") && !file.getFileName().toString().equals("RandomShuffler.java")) {
                violations.add(file.getFileName() + " shuffles directly; use the injected Shuffler");
            }
        }
        assertTrue(violations.isEmpty(), String.join("\n", violations));
    }

    @Test
    void everyRuleStrategyAndBonusClassIsReferencedByATest() throws IOException {
        String allTests = sources(TEST).stream().map(p -> {
            try { return Files.readString(p); } catch (IOException e) { throw new RuntimeException(e); }
        }).collect(Collectors.joining("\n"));

        Pattern impl = Pattern.compile(
                "class (\\w+)[^{]*implements[^{]*\\b(ScoringRule|ChoiceScoringRule|GameBonus|TieBreaker|PassingStrategy|PlayerController)\\b");
        List<String> untested = new ArrayList<>();
        for (Path file : sources(MAIN)) {
            Matcher m = impl.matcher(Files.readString(file));
            while (m.find()) {
                if (!allTests.contains(m.group(1))) {
                    untested.add(m.group(1) + " (" + m.group(2) + ")");
                }
            }
        }
        assertTrue(untested.isEmpty(), "Add a test for: " + untested);
    }

    @Test
    void everyEditionIsCoveredByADeckStructureTest() throws IOException {
        // An EditionDefinition must ship with a test of its own deck (28 unique cards, regions, scoring examples).
        List<Path> editions;
        try (Stream<Path> s = Files.walk(MAIN.resolve("edition"))) {
            editions = s.filter(p -> p.getFileName().toString().endsWith("Edition.java")
                    && !p.getFileName().toString().equals("EditionDefinition.java")).collect(Collectors.toList());
        }
        String allTests = sources(TEST).stream().map(p -> {
            try { return Files.readString(p); } catch (IOException e) { throw new RuntimeException(e); }
        }).collect(Collectors.joining("\n"));
        for (Path e : editions) {
            String name = e.getFileName().toString().replace(".java", "");
            assertTrue(allTests.contains(name), name + " has no test");
        }
    }
}
