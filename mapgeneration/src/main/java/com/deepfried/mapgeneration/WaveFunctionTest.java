package com.deepfried.mapgeneration;

import com.shdwfghtr.explore.Sector;

import java.util.Map;
import java.util.Random;

class WaveFunctionTest {
    public static void main (String[] arg) {
        checkRulesAreSymmetric();

        long seed = arg.length > 0 ? Long.parseLong(arg[0]) : new Random().nextLong();
        MapGenerator generator = new MapGenerator(seed);
        WaveFunction<Character> waveFunction = generator.generate(Sector.WIDTH, Sector.HEIGHT);

        System.out.println("seed " + seed + ", attempts " + generator.getAttempts());
        System.out.println(waveFunction.toString());
    }

    // if A allows B on one side, B has to allow A on the opposite side
    private static void checkRulesAreSymmetric() {
        // rules are ordered up, down, left, right, so flipping the last bit gives the opposite side
        String[] sides = {"above", "below", "left of", "right of"};
        int asymmetric = 0;

        for (Map.Entry<Character, String[]> rule : TileCell.validityRules.entrySet()) {
            char tile = rule.getKey();
            for (int side = 0; side < sides.length; side++) {
                for (char other : rule.getValue()[side].toCharArray()) {
                    String[] otherRules = TileCell.validityRules.get(other);
                    if (otherRules == null) {
                        System.out.println("note: '" + tile + "' allows '" + other + "', which has no rules yet");
                    } else if (otherRules[side ^ 1].indexOf(tile) < 0) {
                        System.out.println("'" + tile + "' allows '" + other + "' " + sides[side]
                                + " it, but not the other way around");
                        asymmetric++;
                    }
                }
            }
        }

        if (asymmetric > 0)
            throw new AssertionError(asymmetric + " asymmetric adjacency rules");
    }
}
