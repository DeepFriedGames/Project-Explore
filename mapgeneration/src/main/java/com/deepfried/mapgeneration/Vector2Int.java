package com.deepfried.mapgeneration;

public class Vector2Int {
    public int x,y;

    public Vector2Int(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public Vector2Int plus(Vector2Int other) {
        return new Vector2Int(this.x + other.x, this.y + other.y);
    }

    public Vector2Int minus(Vector2Int other) {
        return new Vector2Int(this.x - other.x, this.y - other.y);
    }

    @Override
    public boolean equals(Object obj) {
        if(obj instanceof Vector2Int) {
            Vector2Int other = (Vector2Int) obj;
            return this.x == other.x && this.y == other.y;
        }
        return super.equals(obj);
    }
}
