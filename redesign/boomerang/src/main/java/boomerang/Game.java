package boomerang;

import java.util.*;
import java.util.concurrent.*;

/**
 * Edition-independent game engine (Template Method). It owns the round loop, dealing,
 * simultaneous drafting, hand passing and winner selection. Editions supply the deck,
 * the scoring and the end-of-round bonuses by implementing the abstract methods.
 */
public abstract class Game {
    public static final int MIN_PLAYERS = 2;
    public static final int MAX_PLAYERS = 4;
    public static final int ROUNDS = 4;
    public static final int HAND_SIZE = 7;

    protected final IServer server;
    protected final List<IClient> clients;
    protected final List<Player> players = new ArrayList<>();
    protected final Random random;
    protected List<Card> drawPile = new ArrayList<>();
    /** Zero-based number of the round being played; available to {@link #getPassTargetIndex}. */
    protected int currentRound;

    protected Game(IServer server, List<IClient> clients, Random random) {
        this.server = Objects.requireNonNull(server, "server");
        Objects.requireNonNull(clients, "clients");
        if (!isValidPlayerCount(clients.size()))
            throw new IllegalArgumentException("The game is for " + MIN_PLAYERS + "-" + MAX_PLAYERS
                    + " players, got " + clients.size());               // Requirement 1
        this.random = Objects.requireNonNull(random, "random");
        this.clients = new ArrayList<>(clients);
        for (int i = 0; i < clients.size(); i++) players.add(new Player(i, clients.get(i)));
    }

    public static boolean isValidPlayerCount(int n) { return n >= MIN_PLAYERS && n <= MAX_PLAYERS; }

    // ------------------------------------------------------------------ edition hooks

    /** A fresh, unshuffled list containing every card of the edition. */
    protected abstract List<Card> createDeck();

    /** Round-wide bonuses that depend on all players at once (e.g. region completion). Called before scoring. */
    protected abstract void awardRoundBonuses();

    /** Scores one player's finished 7-card draft, updates the player's ScoreSheet and returns the points added. */
    public abstract int calculateRoundScore(Player p);

    // ------------------------------------------------------------------ template

    /** Plays the whole game: four rounds, then announces the winner. */
    public void startGame() {
        try {
            for (int round = 0; round < ROUNDS; round++) playRound(round);   // Requirements 11, 12
            announceWinners();
        } catch (NetworkException e) {
            broadcastQuietly("The game was aborted: " + e.getMessage());
            throw e;
        } finally {
            server.close();
        }
    }

    protected void playRound(int round) {
        currentRound = round;
        broadcast("\n=== Round " + (round + 1) + " of " + ROUNDS + " ===");
        dealCards();
        playDraftingPhase();
        collectCatchCards();
        revealFullDrafts();
        awardRoundBonuses();
        for (Player p : players) calculateRoundScore(p);
    }

    /** Requirements 2-4 (and 11): fresh deck, shuffled, 7 cards to every player. */
    protected void dealCards() {
        drawPile = createDeck();
        Collections.shuffle(drawPile, random);
        if (drawPile.size() < players.size() * HAND_SIZE)
            throw new IllegalStateException("Deck too small for " + players.size() + " players");
        for (Player p : players) p.resetForRound();
        for (Player p : players)
            for (int i = 0; i < HAND_SIZE; i++) p.addToHand(drawPile.remove(0));
    }

    /** Requirements 5-8: six rounds of pick-and-pass. The last card in hand is dealt with afterwards. */
    public void playDraftingPhase() {
        int draftSteps = HAND_SIZE - 1;
        for (int step = 0; step < draftSteps; step++) {
            boolean finalCard = (step == draftSteps - 1);
            collectDraftChoices();
            passHands(finalCard);
            if (step > 0) revealDrafts();   // step 0 is the secret Throw card
        }
    }

    /** Requirement 7: all players choose at the same time (one thread each). */
    protected void collectDraftChoices() {
        ExecutorService pool = Executors.newFixedThreadPool(players.size());
        try {
            List<Callable<Void>> tasks = new ArrayList<>();
            for (Player p : players) {
                tasks.add(() -> {
                    p.addCardToDraft(askForCard(p));
                    return null;
                });
            }
            for (Future<Void> f : pool.invokeAll(tasks)) f.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Drafting was interrupted", e);
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException) throw (RuntimeException) cause;
            throw new IllegalStateException(cause);
        } finally {
            pool.shutdownNow();
        }
    }

    /** Requirements 6 and 9: every player's remaining hand goes to the player chosen by getPassTargetIndex. */
    protected void passHands(boolean finalCard) {
        int n = players.size();
        List<List<Card>> next = new ArrayList<>(Collections.nCopies(n, (List<Card>) null));
        for (int i = 0; i < n; i++) {
            int target = getPassTargetIndex(i, currentRound, finalCard);
            if (next.get(target) != null) throw new IllegalStateException("Two players pass to player " + target);
            next.set(target, new ArrayList<>(players.get(i).getHand()));
        }
        for (int i = 0; i < n; i++) players.get(i).setHand(next.get(i));
    }

    /**
     * Where does player {@code currentIndex} send the hand? Default: next player while drafting,
     * previous player for the final (Catch) card. Override to alternate directions (requirement 13).
     */
    protected int getPassTargetIndex(int currentIndex, int round, boolean isFinalCard) {
        int n = players.size();
        return isFinalCard ? (currentIndex - 1 + n) % n : (currentIndex + 1) % n;
    }

    protected void collectCatchCards() {
        for (Player p : players) p.claimCatchCard();
    }

    // ------------------------------------------------------------------ interaction helpers

    protected Card askForCard(Player p) {
        showStatus(p);
        while (true) {
            List<String> letters = new ArrayList<>();
            for (Card c : p.getHand()) letters.add(c.letter);
            p.sendMessage("Type the letter of the card to draft. " + IClient.OPTIONS_PREFIX
                    + String.join(", ", letters) + "]");
            Card chosen = p.findInHand(p.readMessage());
            if (chosen != null) return chosen;
            p.sendMessage("That is not one of the cards in your hand, try again.");
        }
    }

    protected boolean askYesNo(Player p, String question) {
        while (true) {
            p.sendMessage(question + " " + IClient.YES_NO_HINT);
            String answer = p.readMessage().trim();
            if (answer.equalsIgnoreCase("Y")) return true;
            if (answer.equalsIgnoreCase("N")) return false;
            p.sendMessage("Please answer Y or N.");
        }
    }

    private void showStatus(Player p) {
        if (p.getDraft().isEmpty()) p.sendMessage("You haven't drafted any cards yet");
        else p.sendMessage("\n*****************************\nYour current draft:\n"
                + CardFormatter.format(p.getDraft()));
        if (!p.getScoreSheet().getVisitedSites().isEmpty())
            p.sendMessage("Sites from previous rounds: " + new TreeSet<>(p.getScoreSheet().getVisitedSites()));
        p.sendMessage("\nYour current hand:\n" + CardFormatter.format(p.getHand()));
    }

    /** Requirement 7: show everyone's picks except the hidden Throw card (requirement 5). */
    protected void revealDrafts() {
        for (Player owner : players) {
            List<Card> visible = owner.getDraft().subList(1, owner.getDraft().size());
            broadcast("Player " + owner.getId() + " has drafted:\n" + CardFormatter.format(visible));
        }
    }

    /** At the end of the round the Throw card is no longer secret. */
    protected void revealFullDrafts() {
        for (Player owner : players)
            broadcast("Player " + owner.getId() + "'s full draft (Throw card first, Catch card last):\n"
                    + CardFormatter.format(owner.getDraft()));
    }

    protected void broadcast(String message) {
        for (Player p : players) p.sendMessage(message);
    }

    private void broadcastQuietly(String message) {
        for (Player p : players) {
            try { p.sendMessage(message); } catch (NetworkException ignored) { /* that one is gone */ }
        }
    }

    // ------------------------------------------------------------------ result

    /** Requirement 12: highest total wins; ties are broken by Throw & Catch points. Still tied -> several winners. */
    public List<Player> determineWinners() {
        Comparator<Player> byScore = Comparator
                .comparingInt((Player p) -> p.getScoreSheet().getTotalScore())
                .thenComparingInt(p -> p.getScoreSheet().getThrowCatchScore());
        Player best = Collections.max(players, byScore);
        List<Player> winners = new ArrayList<>();
        for (Player p : players) if (byScore.compare(p, best) == 0) winners.add(p);
        return winners;
    }

    protected void announceWinners() {
        StringBuilder board = new StringBuilder("\n*********************************************\nFinal scores:");
        for (Player p : players) board.append("\nPlayer ").append(p.getId()).append(": ").append(p.getScoreSheet().summary());
        broadcast(board.toString());
        List<Player> winners = determineWinners();
        int points = winners.get(0).getScoreSheet().getTotalScore();
        if (winners.size() == 1) {
            broadcast("The winner is player " + winners.get(0).getId() + " with " + points + " points");
        } else {
            StringBuilder ids = new StringBuilder();
            for (Player w : winners) ids.append(ids.length() == 0 ? "" : ", ").append(w.getId());
            broadcast("The winners are players " + ids + " who tied with " + points + " points");
        }
    }

    public List<Player> getPlayers() { return Collections.unmodifiableList(players); }
}
