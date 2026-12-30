package com.shdwfghtr.explore;

import com.badlogic.gdx.Gdx;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** What each creature drops, read from assets/drops.txt. Change the numbers there, not here. */
public class DropTable {
    private static final Pattern FIRST = Pattern.compile("(.+?) (?:nothing|midasium (\\d+)(?:-(\\d+))?(?: of (\\d+))?)");
    private static final Pattern REFILL = Pattern.compile("(small oxygen|large oxygen|missile|armor) (\\d+)%");

    private static DropTable table;

    private final Map<String, Row> rows = new HashMap<String, Row>();

    /** One creature's line. */
    public static class Row {
        /** How many pieces of midasium, and what each is worth. All zero for one that drops no midasium. */
        public int fewest, most;
        public long value = 1;
        /** The chance of each refill, in percent, by the name of its item. */
        private final Map<String, Integer> refills = new LinkedHashMap<String, Integer>();

        /** The item for this roll from 0 to 100, or null for none. Missiles and armor that the player has no room for
         *  are never given, and don't make anything else likelier. */
        public String getRefill(float roll, int maxMissiles, int maxArmor) {
            for(Map.Entry<String, Integer> refill : refills.entrySet()) {
                roll -= refill.getValue();
                if(roll >= 0) continue;
                String item = refill.getKey();
                if(item.equals("item_ammo") && maxMissiles == 0 || item.equals("item_armor") && maxArmor == 0) break;
                return item;
            }
            return null;
        }
    }

    /** The game's own table. The file is only read the first time. */
    public static DropTable get() {
        if(table == null) table = parse(Gdx.files.internal("drops.txt").readString("UTF-8"));
        return table;
    }

    public static DropTable parse(String text) {
        DropTable result = new DropTable();
        for(String line : text.split("\n")) {
            line = line.replaceAll("#.*", "").trim().replaceAll("\\s+", " ");
            if(line.isEmpty()) continue;
            String[] parts = line.split(" ?, ?");
            Matcher first = FIRST.matcher(parts[0]);
            if(!first.matches()) throw new IllegalArgumentException("drops.txt: " + line);
            Row row = new Row();
            if(first.group(2) != null) {
                row.fewest = Integer.parseInt(first.group(2));
                row.most = first.group(3) == null ? row.fewest : Integer.parseInt(first.group(3));
                if(first.group(4) != null) row.value = Long.parseLong(first.group(4));
            }
            int total = 0;
            for(int i = 1; i < parts.length; i++) {
                Matcher refill = REFILL.matcher(parts[i]);
                if(!refill.matches()) throw new IllegalArgumentException("drops.txt: " + line);
                String item = refill.group(1).equals("small oxygen") ? "item_O2_small"
                        : refill.group(1).equals("large oxygen") ? "item_O2_large"
                        : refill.group(1).equals("missile") ? "item_ammo" : "item_armor";
                int chance = Integer.parseInt(refill.group(2));
                total += chance;
                row.refills.put(item, chance);
            }
            if(row.most < row.fewest || total > 100 || result.rows.put(first.group(1), row) != null)
                throw new IllegalArgumentException("drops.txt: " + line);
        }
        return result;
    }

    /** The row for a creature, by the name of its picture or of its row, on a planet of this type. Null if it has no row. */
    public Row getRow(String picture, String planetType) {
        String creature = picture.replaceFirst("^(enemy|boss)_", "").replaceFirst("_(left|right)$", "")
                .replace("smart_", "").replace('_', ' ');
        Row row = rows.get(creature + " on " + planetType.replaceFirst("^planet_", ""));
        return row != null ? row : rows.get(creature);
    }
}
