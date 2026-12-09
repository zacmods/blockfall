package com.zacmods.blockfall.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Blockfall's shape order: a bag of 14 (two of each shape) is shuffled and dealt out, then a
 * new bag is filled. Every 14 shapes from the start of a bag hold exactly two of each.
 */
public final class DoubleBagRandomizer implements ShapeSource {
    private final SplitMix64 rng;
    private final List<Shape> bag = new ArrayList<>(14);

    public DoubleBagRandomizer(long seed) {
        this.rng = new SplitMix64(seed);
    }

    @Override
    public Shape next() {
        if (bag.isEmpty()) {
            refill();
        }
        return bag.remove(bag.size() - 1);
    }

    /** Shapes still in the current bag, in the order they will be dealt. For saving. */
    public List<Shape> remainingInBag() {
        List<Shape> out = new ArrayList<>(bag);
        java.util.Collections.reverse(out);
        return out;
    }

    public long rngState() {
        return rng.state();
    }

    /** Restores a saved randomizer: its generator state and the shapes left in its bag. */
    public void restore(long rngState, List<Shape> remainingInDealOrder) {
        rng.setState(rngState);
        bag.clear();
        bag.addAll(remainingInDealOrder);
        java.util.Collections.reverse(bag);
    }

    private void refill() {
        for (Shape s : Shape.values()) {
            bag.add(s);
            bag.add(s);
        }
        // Fisher-Yates shuffle.
        for (int i = bag.size() - 1; i > 0; i--) {
            int j = rng.nextInt(i + 1);
            Shape tmp = bag.get(i);
            bag.set(i, bag.get(j));
            bag.set(j, tmp);
        }
    }
}
