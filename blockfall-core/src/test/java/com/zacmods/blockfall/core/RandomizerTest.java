package com.zacmods.blockfall.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RandomizerTest {

    @Test
    void everyBagOfFourteenHoldsTwoOfEachShape() {
        DoubleBagRandomizer r = new DoubleBagRandomizer(42);
        for (int bag = 0; bag < 200; bag++) {
            Map<Shape, Integer> counts = new EnumMap<>(Shape.class);
            for (int i = 0; i < 14; i++) {
                counts.merge(r.next(), 1, Integer::sum);
            }
            for (Shape s : Shape.values()) {
                assertEquals(2, counts.getOrDefault(s, 0), "bag " + bag + " shape " + s);
            }
        }
    }

    @Test
    void sameSeedGivesSameOrder() {
        assertEquals(deal(new DoubleBagRandomizer(7), 100), deal(new DoubleBagRandomizer(7), 100));
        assertNotEquals(deal(new DoubleBagRandomizer(7), 100), deal(new DoubleBagRandomizer(8), 100));
    }

    @Test
    void savedStateCarriesOnWithTheSameOrder() {
        DoubleBagRandomizer original = new DoubleBagRandomizer(99);
        deal(original, 23); // part-way through the second bag

        DoubleBagRandomizer restored = new DoubleBagRandomizer(0);
        restored.restore(original.rngState(), original.remainingInBag());

        assertEquals(deal(original, 60), deal(restored, 60));
    }

    private static List<Shape> deal(DoubleBagRandomizer r, int n) {
        List<Shape> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            out.add(r.next());
        }
        return out;
    }
}
