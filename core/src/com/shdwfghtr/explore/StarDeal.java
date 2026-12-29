package com.shdwfghtr.explore;

import com.badlogic.gdx.utils.Array;

import java.util.Collections;
import java.util.List;
import java.util.ArrayList;
import java.util.Random;
import java.util.Set;

/** Hands out the upgrades of a new star system like cards, so that its planets don't repeat each other. It's saved with
 *  the star system, because it depends on what the player had when they arrived. */
public class StarDeal {
    //to be tuned
    /** The fewest major upgrades in a star system. Every planet has at least one. */
    static final int MIN_MAJOR = 4;
    /** So many of them are ones the player doesn't have yet, as long as there are any. */
    static final int MIN_NEW = 2;
    /** Each planet also has from 1 to this many of the smaller ones. */
    static final int MAX_SMALL = 3;

    private static final Upgrade[] SMALL = {Upgrade.OXYGEN_TANK, Upgrade.MISSILES, Upgrade.ARMOR};

    private final Random random;
    private final Set<Upgrade> owned;
    private final ArrayList<Upgrade> dealt = new ArrayList<Upgrade>();
    private int fresh;

    private StarDeal(Random random, Set<Upgrade> owned) {
        this.random = random;
        this.owned = owned;
    }

    /** @param stages of the planets, in order
     *  @param owned what the player has already
     *  @return the upgrades of each planet, the major ones first */
    public static Upgrade[][] deal(long seed, Upgrade.Stage[] stages, Set<Upgrade> owned) {
        return new StarDeal(new Random(seed), owned).deal(stages);
    }

    private Upgrade[][] deal(Upgrade.Stage[] stages) {
        int planets = stages.length;
        ArrayList<ArrayList<Upgrade>> small = new ArrayList<ArrayList<Upgrade>>(), major = new ArrayList<ArrayList<Upgrade>>();
        for(int i = 0; i < planets; i++) {
            small.add(new ArrayList<Upgrade>());
            major.add(new ArrayList<Upgrade>());
            int count = 1 + random.nextInt(MAX_SMALL);
            for(int n = 0; n < count; n++) small.get(i).add(SMALL[random.nextInt(SMALL.length)]);
            dealt.addAll(small.get(i));
        }

        //one card for each planet, then a second for some if that's too few
        List<Integer> places = new ArrayList<Integer>();
        for(int i = 0; i < planets; i++) places.add(i);
        Collections.shuffle(places, random);
        for(int i = 0; places.size() < MIN_MAJOR; i++) places.add(places.get(i));
        //the early ones first, because the later ones can need them
        for(Upgrade.Stage stage : Upgrade.Stage.values())
            for(int place : places)
                if(stages[place] == stage) major.get(place).add(draw(stage));

        Upgrade[][] result = new Upgrade[planets][];
        for(int i = 0; i < planets; i++) {
            major.get(i).addAll(small.get(i));
            result[i] = major.get(i).toArray(new Upgrade[0]);
        }
        return result;
    }

    private Upgrade draw(Upgrade.Stage stage) {
        ArrayList<Upgrade> cards = getCards(stage);
        if(cards.isEmpty()) //then one that belongs elsewhere
            cards = getCards(stage == Upgrade.Stage.EARLY ? Upgrade.Stage.MID : Upgrade.Stage.EARLY);
        if(fresh < MIN_NEW) {
            ArrayList<Upgrade> missing = new ArrayList<Upgrade>(cards);
            missing.removeAll(owned);
            if(!missing.isEmpty()) cards = missing;
        }
        Upgrade card = cards.get(random.nextInt(cards.size()));
        if(!owned.contains(card)) fresh++;
        dealt.add(card);
        return card;
    }

    /** What's left of this stage that the player could use. */
    private ArrayList<Upgrade> getCards(Upgrade.Stage stage) {
        ArrayList<Upgrade> cards = new ArrayList<Upgrade>();
        for(Upgrade card : Upgrade.values()) {
            Upgrade needed = card.getNeeded();
            if(card.stage == stage && !dealt.contains(card)
                    && (needed == null || owned.contains(needed) || dealt.contains(needed))) cards.add(card);
        }
        return cards;
    }

    // ---- saving ----------------------------------------------------------

    /** One line, such as BALL,ARMOR;BOMBS,MISSILES for two planets. */
    public static String write(Upgrade[][] deal) {
        StringBuilder line = new StringBuilder();
        for(Upgrade[] planet : deal) {
            if(line.length() > 0) line.append(';');
            for(int i = 0; i < planet.length; i++) line.append(i == 0 ? "" : ",").append(planet[i].name());
        }
        return line.toString();
    }

    public static Upgrade[][] read(String line) {
        String[] planets = line.split(";");
        Upgrade[][] deal = new Upgrade[planets.length][];
        for(int i = 0; i < planets.length; i++) {
            Array<Upgrade> upgrades = new Array<Upgrade>(Upgrade.class);
            for(String name : planets[i].split(",")) upgrades.add(Upgrade.valueOf(name));
            deal[i] = upgrades.toArray();
        }
        return deal;
    }
}
