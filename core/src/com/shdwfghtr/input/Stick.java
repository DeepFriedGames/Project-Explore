package com.shdwfghtr.input;

/** Turns the place a stick is pushed to into left, right, up and down. It goes by the angle, so up and down are
 *  noticed while walking too. Up can be a little push, because the player keeps walking while aiming up. Down makes
 *  them stop, so it has to be clearly meant. */
class Stick {
    //degrees away from sideways
    private static final float UP_ANGLE = 25, DOWN_ANGLE = 50;
    private static final float STEEP_ANGLE = 65;  //from here it's only up or down, without walking
    private static final float GRACE = 8;  //what was chosen stays for this much longer, so a thumb can shake a little
    private static final float AIM_GRACE = 0.9f;  //the same, for how far it has to be pushed

    private int sideways, vertical;  //1 is right or up, -1 is left or down

    /** Where the stick is now, from -1 to 1 with up above 0, and how far it has to be pushed for walking and aiming. */
    void move(float x, float y, float walkZone, float aimZone) {
        double angle = Math.toDegrees(Math.atan2(Math.abs(y), Math.abs(x)));
        int side = (int) Math.signum(x), height = (int) Math.signum(y);

        float needed = height > 0 ? UP_ANGLE : DOWN_ANGLE;
        if(vertical != 0 && vertical == height) {
            needed -= GRACE;
            aimZone *= AIM_GRACE;
        }
        vertical = Math.sqrt(x * x + y * y) > aimZone && angle > needed ? height : 0;

        float steep = STEEP_ANGLE + (sideways != 0 && sideways == side ? GRACE : -GRACE);
        sideways = Math.abs(x) > walkZone && (vertical == 0 || angle < steep) ? side : 0;
    }

    boolean isPushed(String input) {
        if(input.equals("left")) return sideways < 0;
        if(input.equals("right")) return sideways > 0;
        if(input.equals("down")) return vertical < 0;
        return input.equals("up") && vertical > 0;
    }
}
