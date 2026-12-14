package boomerang.network;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import boomerang.model.Card;
import boomerang.model.PlayerId;
import boomerang.model.Symbol;
import boomerang.model.SymbolCategory;
import boomerang.player.ChoiceRequest;
import boomerang.player.PlayerView;

/**
 * Line-based text encoding: {@code TYPE|field|field...}. Cards are {@code id~name~region~number~symbols},
 * lists use ';', symbols use ',' and ':'. Reserved characters in free text are percent-escaped (and restored on decode),
 * so no text can corrupt the framing and nothing is lost on the way.
 */
public final class MessageCodec {
    private MessageCodec() { }

    public static String encode(Message m) {
        return switch (m) {
            case Message.Welcome w -> "WELCOME|" + esc(w.playerId()) + "|" + esc(w.edition());
            case Message.Text t -> "TEXT|" + esc(t.text());
            case Message.PromptThrow p -> "PROMPT_THROW|" + encodeView(p.view());
            case Message.PromptDraft p -> "PROMPT_DRAFT|" + encodeView(p.view());
            case Message.PromptChoice p -> "PROMPT_CHOICE|" + encodeChoice(p.request());
            case Message.Answer a -> "ANSWER|" + esc(a.value());
            case Message.GameOver g -> "GAME_OVER|" + esc(g.text());
        };
    }

    public static Message decode(String line) {
        if (line == null || line.isBlank()) {
            throw new NetworkException("Empty message");
        }
        String[] f = line.split("\\|", -1);
        try {
            return switch (f[0]) {
                case "WELCOME" -> new Message.Welcome(unesc(f[1]), unesc(f[2]));
                case "TEXT" -> new Message.Text(unesc(f[1]));
                case "PROMPT_THROW" -> new Message.PromptThrow(decodeView(f));
                case "PROMPT_DRAFT" -> new Message.PromptDraft(decodeView(f));
                case "PROMPT_CHOICE" -> new Message.PromptChoice(decodeChoice(f));
                case "ANSWER" -> new Message.Answer(unesc(f[1]));
                case "GAME_OVER" -> new Message.GameOver(unesc(f[1]));
                default -> throw new NetworkException("Unknown message type: " + f[0]);
            };
        } catch (IndexOutOfBoundsException | IllegalArgumentException e) {
            throw new NetworkException("Malformed message: " + line, e);
        }
    }

    // ---- views and choices ------------------------------------------------------------------

    private static String encodeView(PlayerView v) {
        List<String> opponents = new ArrayList<>();
        v.opponentsDrafted().forEach((id, cards) -> opponents.add(esc(id.value()) + "=" + encodeCards(cards)));
        return String.join("|",
                esc(v.self().value()),
                String.valueOf(v.roundNumber()),
                encodeCards(v.hand()),
                v.throwCard().map(c -> encodeCards(List.of(c))).orElse(""),
                encodeCards(v.drafted()),
                String.join("#", opponents));
    }

    private static PlayerView decodeView(String[] f) {
        Map<PlayerId, List<Card>> opponents = new LinkedHashMap<>();
        if (!f[6].isEmpty()) {
            for (String entry : f[6].split("#", -1)) {
                int eq = entry.indexOf('=');
                opponents.put(new PlayerId(unesc(entry.substring(0, eq))), decodeCards(entry.substring(eq + 1)));
            }
        }
        List<Card> throwCards = decodeCards(f[4]);
        return new PlayerView(new PlayerId(unesc(f[1])), Integer.parseInt(f[2]), decodeCards(f[3]),
                throwCards.isEmpty() ? Optional.empty() : Optional.of(throwCards.get(0)),
                decodeCards(f[5]), opponents);
    }

    private static String encodeChoice(ChoiceRequest r) {
        List<String> options = new ArrayList<>();
        r.optionsWithPoints().forEach((name, pts) -> options.add(esc(name) + "=" + pts));
        return esc(r.ruleName()) + "|" + String.join(";", options) + "|" + encodeCards(r.roundCards());
    }

    private static ChoiceRequest decodeChoice(String[] f) {
        Map<String, Integer> options = new LinkedHashMap<>();
        if (!f[2].isEmpty()) {
            for (String o : f[2].split(";", -1)) {
                int eq = o.lastIndexOf('=');
                options.put(unesc(o.substring(0, eq)), Integer.parseInt(o.substring(eq + 1)));
            }
        }
        return new ChoiceRequest(unesc(f[1]), options, decodeCards(f[3]));
    }

    // ---- cards ------------------------------------------------------------------------------

    static String encodeCards(List<Card> cards) {
        List<String> out = new ArrayList<>();
        for (Card c : cards) {
            List<String> symbols = new ArrayList<>();
            c.symbols().forEach((cat, s) -> symbols.add(cat.name() + ":" + esc(s.name()) + ":" + s.value()));
            out.add(String.join("~", esc(c.siteId()), esc(c.siteName()), esc(c.region()),
                    String.valueOf(c.throwNumber()), String.join(",", symbols)));
        }
        return String.join(";", out);
    }

    static List<Card> decodeCards(String s) {
        List<Card> cards = new ArrayList<>();
        if (s.isEmpty()) {
            return cards;
        }
        for (String token : s.split(";", -1)) {
            String[] f = token.split("~", -1);
            Map<SymbolCategory, Symbol> symbols = new EnumMap<>(SymbolCategory.class);
            if (!f[4].isEmpty()) {
                for (String sym : f[4].split(",", -1)) {
                    String[] p = sym.split(":", -1);
                    symbols.put(SymbolCategory.valueOf(p[0]), new Symbol(unesc(p[1]), Integer.parseInt(p[2])));
                }
            }
            cards.add(new Card(unesc(f[0]), unesc(f[1]), unesc(f[2]), Integer.parseInt(f[3]), symbols));
        }
        return cards;
    }

    private static final String RESERVED = "%|~;,:=#\r\n";

    /** Reversible escaping: each reserved character becomes %XX, so free text can never break the framing. */
    static String esc(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        for (char ch : s.toCharArray()) {
            if (RESERVED.indexOf(ch) >= 0) {
                sb.append('%').append(String.format("%02X", (int) ch));
            } else {
                sb.append(ch);
            }
        }
        return sb.toString();
    }

    static String unesc(String s) {
        if (s.indexOf('%') < 0) {
            return s;
        }
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '%') {
                sb.append((char) Integer.parseInt(s.substring(i + 1, i + 3), 16));
                i += 2;
            } else {
                sb.append(ch);
            }
        }
        return sb.toString();
    }
}
