package com.zacmods.blockfall.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A board's best games, highest score first. Ties keep the earlier game ahead. */
public final class HighScores {
    public static final int SIZE = 5;

    public record Entry(String player, long score, int lines, Difficulty difficulty) {
    }

    private final List<Entry> entries = new ArrayList<>();

    public List<Entry> entries() {
        return Collections.unmodifiableList(entries);
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    /** The best score, or 0 if there are none. */
    public long best() {
        return entries.isEmpty() ? 0 : entries.get(0).score();
    }

    /**
     * Adds a finished game if it makes the table. Games that scored nothing don't count.
     *
     * @return its place (1 is best), or 0 if it didn't make the table
     */
    public int submit(Entry entry) {
        if (entry.score() <= 0) {
            return 0;
        }
        int place = 0;
        while (place < entries.size() && entries.get(place).score() >= entry.score()) {
            place++;
        }
        if (place >= SIZE) {
            return 0;
        }
        entries.add(place, new Entry(clean(entry.player()), entry.score(), entry.lines(), entry.difficulty()));
        while (entries.size() > SIZE) {
            entries.remove(entries.size() - 1);
        }
        return place + 1;
    }

    /** One line of text for saving: {@code name|score|lines|DIFFICULTY;...}. */
    public String save() {
        StringBuilder b = new StringBuilder();
        for (Entry e : entries) {
            b.append(e.player()).append('|').append(e.score()).append('|').append(e.lines()).append('|')
                    .append(e.difficulty().name()).append(';');
        }
        return b.toString();
    }

    /** Reads {@link #save()}. Damaged entries are skipped, never thrown. */
    public static HighScores load(String data) {
        HighScores table = new HighScores();
        if (data == null) {
            return table;
        }
        for (String part : data.split(";")) {
            String[] f = part.split("\\|");
            if (f.length != 4) {
                continue;
            }
            try {
                table.submit(new Entry(f[0], Long.parseLong(f[1]), Integer.parseInt(f[2]), Difficulty.valueOf(f[3])));
            } catch (IllegalArgumentException ignored) {
                // skip a damaged entry
            }
        }
        return table;
    }

    private static String clean(String name) {
        String n = name == null || name.isBlank() ? "?" : name.replaceAll("[|;\\n]", "_");
        return n.length() > 16 ? n.substring(0, 16) : n;
    }
}
