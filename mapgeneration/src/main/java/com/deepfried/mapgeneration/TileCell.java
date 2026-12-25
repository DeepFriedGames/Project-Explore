package com.deepfried.mapgeneration;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

public class TileCell extends WaveCell<Character> {
    public TileCell(int x, int y) {
        super(x, y);
        this.superposition = new ArrayList<>(validityRules.keySet());
    }

    @Override
    public void collapse(Random random) {
        float sum = 0f;

        for(char id : superposition){
            sum += weights.get(id);
        }

        float roll = random.nextFloat();
        for(char id : superposition) {
            float normalWeight = weights.get(id) / sum;
            if(roll < normalWeight){
                this.superposition.clear();
                this.superposition.add(id);
                return;
            }
            roll -= normalWeight;
        }
    }

    @Override
    public Collection<Vector2Int> getNeighboringPositions() {
        ArrayList<Vector2Int> positions = new ArrayList<>();
        for(Direction direction : Direction.values()){
            positions.add(position.plus(direction.offset));
        }
        return positions;
    }

    @Override
    public boolean isValid(Character other, Vector2Int position) {
        Direction direction = getDirection(position.minus(this.position));
        if (direction == null) return false;

        boolean valid = false;
        for (char id : superposition) {
            if (validityRules.get(id)[direction.index].indexOf(other) >= 0)
                valid = true;
        }
        return valid;
    }

    private Direction getDirection(Vector2Int offset) {
        for (Direction direction : Direction.values())
            if (offset.equals(direction.offset))
                return direction;

        return null;
    }

    @Override
    public String toString() {
        if (getEntropy() > 0) {
            return "&";
        } else if (getEntropy() == 0) {
            return superposition.get(0).toString();
        } else {
            return "~";
        }
    }

    public static final Map<Character, String[]> validityRules = new HashMap<>();
    private static Map<Character, Float> weights = new HashMap<>();

    static {
        weights.put(' ', 0.50f);
        weights.put('I', 0.01f);
        weights.put('>', 0.01f);
        weights.put('*', 0.02f);
        weights.put('+', 0.02f);
        weights.put('0', 0.04f);
        weights.put('1', 0.1f);
        weights.put('2', 0.1f);
        weights.put('3', 0.1f);
        weights.put('4', 0.1f);
        weights.put('5', 0.05f);
        weights.put('6', 0.05f);
        weights.put('7', 0.05f);
        weights.put('8', 0.05f);
        weights.put('9', 0.05f);
        weights.put('\\', 0.1f);
        weights.put('/', 0.1f);
        weights.put('|', 0.1f);
        weights.put('-', 0.1f);
        weights.put('^', 0.1f);
        weights.put('#', 0.1f);
        weights.put('?', 0.02f);
        weights.put('%', 0.1f);
        weights.put('@', 0.02f);
        validityRules.put(' ', new String[] {" 123456*\\/-#?%@+078", " 1234567890^%#+I>\\/-?@", " 1234567890%#I>*+\\/|?@", " 123456789%#I>*+0\\/|?@"});
        validityRules.put('I', new String[] {" ", "59|=", " ", " "});
        validityRules.put('>', new String[] {"> 1234-", ">1234-", "> ", "> "});
        validityRules.put('*', new String[] {"12347-", " ", " ", " "});
        validityRules.put('+', new String[] {"1234| ", "1234 ", " ", " "});
        validityRules.put('0', new String[] {" ", "12345 ", " ", " "});
        validityRules.put('1', new String[] {" 01234568|-^#%>+@", " 1234\\/>*+-#%@", " 1234\\|^@", " 1234/|^@"});
        validityRules.put('2', new String[] {" 01234568|-^#%>+@", " 1234\\/>*+-#%@", " 1234\\|^@", " 1234/|^@"});
        validityRules.put('3', new String[] {" 01234568|-^#%>+@", " 1234\\/>*+-#%@", " 1234\\|^@", " 1234/|^@"});
        validityRules.put('4', new String[] {" 01234568>+|-^#%@", " 1234>*+\\/-#%@", " 1234\\|^@", " 1234/|^@"});
        validityRules.put('5', new String[] {" I0", " 1234", " ", " "});
        validityRules.put('6', new String[] {" ", " 1234-", " ", " "});
        validityRules.put('7', new String[] {" |", " |*", " -^", " -^"});
        validityRules.put('8', new String[] {" ", " 1234-", " ", " "});
        validityRules.put('9', new String[] {" I", "|", " ", " "});
        validityRules.put('\\', new String[] {" 1234", " ", " /", " 1234/"});
        validityRules.put('/', new String[] {" 1234", " ", " 1234\\", " \\"});
        validityRules.put('|', new String[] {"|79I", "|71234+", " -1234^", " 1234^"});
        validityRules.put('-', new String[] {" 1234^>68", " 1234*>", "7-", "7-|"});
        validityRules.put('^', new String[] {" ?", "1234-", "^12347|", "^12347|"});
        validityRules.put('#', new String[] {"# 1234", "# 1234", " ", " "});
        validityRules.put('?', new String[] {" ", " ^", " ?", " ?"});
        validityRules.put('%', new String[] {" %1234", " %1234", " %", " %"});
        validityRules.put('@', new String[] {" 1234", " 1234", "1234 ", " 1234"});
    }

    private enum Direction {
        UP (0, new Vector2Int(0, -1))
        , DOWN(1, new Vector2Int(0, 1))
        , LEFT(2, new Vector2Int(-1, 0))
        , RIGHT(3, new Vector2Int(1, 0));

        int index;
        Vector2Int offset;

        Direction(int index, Vector2Int offset) {
            this.index = index;
            this.offset = offset;
        }
    }
}
