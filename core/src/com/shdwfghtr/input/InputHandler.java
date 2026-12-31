package com.shdwfghtr.input;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.utils.IntSet;
import com.shdwfghtr.asset.ControllerService;
import com.shdwfghtr.entity.Entity;
import com.shdwfghtr.entity.Player;
import com.shdwfghtr.entity.Turret;
import com.shdwfghtr.explore.GameCamera;
import com.shdwfghtr.explore.GameState;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.screens.GameScreen;
import com.shdwfghtr.ui.LeavePlanetDialog;

public class InputHandler extends InputListener {
    private static final float FULL_PUSH = 0.9f;
    static final String[] DIRECTIONS = {"left", "right", "up", "down"};

    Player player;
    GameScreen gameScreen;
    final Stick stick = new Stick();
    private boolean ducking;  //whether holding down keeps the player from walking
    private final IntSet taken = new IntSet(); //presses that a menu had. Letting go of them does nothing either
    static final int NONE = -1;
    //the button that closes a menu once it's let go of, and whether by clicking what's chosen. Until then the player can
    //get their fingers ready
    private int closing = NONE;
    private boolean closingClicks;

    public void act(float delta) {
        if(player == null) return;
        if(gameScreen.getState() == GameState.PLAY && !isDialogOpen()) {
            int direction = getDirection();
            if(direction == 0 && !isInputDown("down")) ducking = false;
            player.push = direction != 0 && turn(direction) ? direction * getPace() : 0;
            //down that's already held aims down as soon as the player is in the air
            if(isInputDown("down") && !player.MORPH && !player.UP && !player.onGround()) {
                player.DOWN = true;
                player.SPIN = false;
            }
            if(isInputDown("shoot"))  {
                if(getPlayer().charge >= Player.MAX_CHARGE)
                    getPlayer().charge = Player.MAX_CHARGE;
                else if((getPlayer().MISSILE && !getPlayer().MORPH && getPlayer().itemActive("charge_missile"))
                        || (getPlayer().MORPH && !getPlayer().MISSILE && getPlayer().itemActive("charge_bomb"))
                        || (!getPlayer().MORPH && !getPlayer().MISSILE && getPlayer().itemActive("charge_shot")))
                    getPlayer().charge *= Player.CHARGE_RATE;
            }
        }}

    /** Turns the player to the left (-1) or right (1). Returns whether they also move that way: on the ground, holding
     *  down makes them stop and crouch instead. In the air they keep moving while aiming down. */
    boolean turn(int direction) {
        player.left = direction < 0;
        boolean down = isInputDown("down") && !player.MORPH && !player.UP;
        if(!down) player.DOWN = false;
        if(!down || !player.onGround()) {
            ducking = false;
            return true;
        }
        if(!ducking) player.stop();  //only once, so a snail can still carry them
        ducking = true;
        player.DOWN = true;
        return false;
    }

    /** -1 while left is held, 1 while right is, and 0 otherwise. */
    int getDirection() {
        return isInputDown("left") ? -1 : isInputDown("right") ? 1 : 0;
    }

    /** The part of the full walking speed to use, from 0 to 1. Buttons and keys are all or nothing. */
    float getPace() {
        return 1;
    }

    /** The pace for a stick, from how far it is pushed at any angle. It reaches full speed a little before its edge. */
    static float getStickPace(float x, float y) {
        return Math.min((float) Math.sqrt(x * x + y * y) / FULL_PUSH, 1);
    }

    /** Passes on the directions of the stick that have changed, just as if their buttons were pressed or released. */
    void moveStick(float x, float y, float walkZone, float aimZone) {
        boolean[] before = new boolean[DIRECTIONS.length];
        for(int i = 0; i < before.length; i++) before[i] = stick.isPushed(DIRECTIONS[i]);
        stick.move(x, y, walkZone, aimZone);
        for(int i = 0; i < before.length; i++)
            if(before[i] && !stick.isPushed(DIRECTIONS[i]))
                inputUp(new InputEvent(), ControllerService.getInput(DIRECTIONS[i]));
        for(int i = 0; i < before.length; i++)
            if(!before[i] && stick.isPushed(DIRECTIONS[i]))
                inputDown(new InputEvent(), ControllerService.getInput(DIRECTIONS[i]));
    }

    boolean isInputDown(String input) {
        return false;
    }

    /** Call on arriving. A back or pause button that's already down was pressed for the screen before, so letting
     *  go of it does nothing here. */
    public void ignoreHeldButtons() {
        for(String input : new String[]{"back", "start"})
            if(isHeld(input)) taken.add(ControllerService.getInput(input));
    }

    boolean isHeld(String input) {
        return isInputDown(input);
    }

    /** Whether Escape or a phone's own Back key is down. */
    static boolean isBackKeyDown() {
        return Gdx.input.isKeyPressed(Input.Keys.ESCAPE) || Gdx.input.isKeyPressed(Input.Keys.BACK);
    }

    /** Menus open when a button is pressed, and close when it's let go of. */
    boolean inputUp(InputEvent event, int inputCode) {
        boolean closes = inputCode == closing;
        if(closes) closing = NONE;
        boolean handled = letGo(event, inputCode); //first, so that nothing fires or jumps
        if(!closes || !isMenuOpen()) return handled;
        if(closingClicks) gameScreen.menuConfirm();
        else gameScreen.menuCancel();
        return true;
    }

    /** Letting go of pause or back closes a menu that was open already. Letting go of a direction, run or shoot always
     *  ends it, whoever it was pressed for, or the player could be left walking, running or charging. Nothing fires or
     *  jumps behind a menu. */
    private boolean letGo(InputEvent event, int inputCode) {
        boolean forMenu = taken.remove(inputCode); //whether it was pressed for a menu
        if(inputCode == ControllerService.getInput("start")) {
            if(forMenu || gameScreen == null || isDialogOpen()) return true;
            if (gameScreen.getState() == GameState.PAUSE)
                gameScreen.setState(GameState.PLAY);
            return true;
        } else if(inputCode == ControllerService.getInput("back") && !forMenu) {
            if(gameScreen != null && isDialogOpen()) //no second one
                gameScreen.menuCancel();
            else if (gameScreen != null && gameScreen.getState() == GameState.PAUSE)
                gameScreen.setState(GameState.PLAY);
            return true;
        }
        if(player == null || gameScreen.getState() == GameState.CUTSCENE) return super.keyUp(event, inputCode);

        if(inputCode == ControllerService.getInput("left") || inputCode == ControllerService.getInput("right")) {
            player.push = 0;
            player.stopIfNotOnGround();
        }
        else if (inputCode == ControllerService.getInput("up")) player.UP = false;
        else if(inputCode == ControllerService.getInput("dash"))	player.RUN = false;
        else if(inputCode == ControllerService.getInput("jump")) {
            if(!forMenu) player.releaseJump(); //a press that clicked something doesn't cut a jump short
        } else if(inputCode == ControllerService.getInput("shoot")) {
            if(gameScreen.isCrossing() && !isMenuOpen()) {
                if(!forMenu) gameScreen.shootAfterCrossing(); //a press during the freeze was ignored
                return true;
            }
            //a charged shot that's let go of behind a menu is dropped
            if(!isMenuOpen() && !forMenu) player.releaseShot();
            player.charge = 1;
        }
        return true;
    }

    boolean inputDown(InputEvent event, int inputCode) {
        if(player == null) return false;
        taken.remove(inputCode); //in case letting go of it was never heard of
        if(isMenuOpen()) {
            pressInMenu(inputCode);
            return true;
        }
        if(opensMenu(inputCode)) {
            take(inputCode); //first, or letting go of it would close the menu again
            openMenu(inputCode);
            return true;
        }
        //nothing jumps or fires while the game is frozen in a door. A jump counts just after, as one pressed early does
        if (gameScreen.isCrossing()) {
            if (inputCode == ControllerService.getInput("jump")) {
                player.bufferJump();
                return true;
            } else if (inputCode == ControllerService.getInput("shoot") || inputCode == ControllerService.getInput("switch")) {
                taken.add(inputCode);
                return true;
            }
        }
        if (gameScreen.getState() == GameState.PLAY) {
            if (inputCode == ControllerService.getInput("up")) {
                if (player.MORPH && !gameScreen.world.isBlocked(player.getX(), player.getTop() + 3)
                        && !gameScreen.world.isBlocked(player.getRight(), player.getTop() + 3)) {
                    player.MORPH = false;
                    player.DOWN = true;
                    player.charge = 1;
                } else {
                    player.DOWN = false;
                    player.UP = true;
                }
            }
            if (inputCode == ControllerService.getInput("down")) {
                if (player.DOWN && player.itemActive("compression_orb")) {
                    player.MORPH = true;
                    player.charge = 1;
                } else {
                    player.DOWN = true;
                    player.SPIN = false;
                }

            }
            if (inputCode == ControllerService.getInput("dash")) {
                if (!player.MORPH && player.itemActive("swift_boots"))
                    player.RUN = true;
            }
            if (inputCode == ControllerService.getInput("switch")) {
                if (player.missiles > 0) {
                    player.MISSILE = !player.MISSILE;
                    player.charge = 1;
                }
            }
            if (inputCode == ControllerService.getInput("jump")) {
                if (player.canJump() && !player.MORPH) {
                    player.jump();
                } else if (player.MORPH && !gameScreen.world.isBlocked(player.getX(), player.getTop() + 3)
                        && !gameScreen.world.isBlocked(player.getRight(), player.getTop() + 3)) {
                    player.MORPH = false;
                    player.DOWN = true;
                    player.charge = 1;
                } else if (!player.MORPH) player.bufferJump();
            }
            if (inputCode == ControllerService.getInput("shoot")) {
                player.SPIN = false; //the taller picture finds its own room under a ceiling
                player.fire();
                player.charge = 1;

                //quick check to make turrets fire when the player does
                for (Entity entity : gameScreen.world.getActiveEntities()) {
                    if (entity instanceof Turret && GameCamera.CURRENT.getBox().overlaps(entity.getBox()))
                        ((Turret) entity).fire();
                }
            }
            return true;
        } else
            return super.keyDown(event, inputCode);
    }

    private boolean opensMenu(int code) {
        return code == ControllerService.getInput("back")
                || code == ControllerService.getInput("start") && gameScreen.getState() == GameState.PLAY;
    }

    /** Opens the pause page or asks about leaving. */
    private void openMenu(int code) {
        closing = NONE; //one still held from the menu before has nothing to do with this one
        if(code == ControllerService.getInput("start")) {
            gameScreen.setState(GameState.PAUSE);
            return;
        }
        player.save();
        player.forgetJump();
        Dialog dialog = new LeavePlanetDialog();
        GdxGame.getUiService().getStage().addActor(dialog);
        dialog.show(GdxGame.getUiService().getStage());
        dialog.toFront();
    }

    /** Clicks what's chosen in a menu. If that closes the menu, it waits until the button is let go of. */
    void confirm(int code) {
        if(gameScreen.menuConfirmCloses()) closeOnRelease(code, true);
        else gameScreen.menuConfirm();
    }

    void closeOnRelease(int code, boolean clicks) {
        closing = code;
        closingClicks = clicks;
    }

    /** A dialog, or the pause page. */
    boolean isMenuOpen() {
        return isDialogOpen() || gameScreen.getState() == GameState.PAUSE;
    }

    /** While a menu is open, the buttons choose and click in it instead of moving the player. */
    private void pressInMenu(int code) {
        //a touch screen taps the menu itself. Only a finger that was already down can get here, or the hidden stick
        if(ControllerService.isTouch()) return;
        //the arrows come first: with jump on an arrow, that arrow still has to move, and never click
        if(code == ControllerService.getInput("left") || code == ControllerService.getInput("up")
                || code == Input.Keys.LEFT || code == Input.Keys.UP)
            gameScreen.menuMove(-1);
        else if(code == ControllerService.getInput("right") || code == ControllerService.getInput("down")
                || code == Input.Keys.RIGHT || code == Input.Keys.DOWN)
            gameScreen.menuMove(1);
        else if(code == ControllerService.getInput("start") && !isDialogOpen())
            return; //on the pause page it resumes, when it's let go of
        else if(code == ControllerService.getInput("jump") || code == ControllerService.getInput("start")
                || code == Input.Keys.ENTER || code == Input.Keys.SPACE)
            confirm(code);
        else return; //back cancels when it's let go of
        taken.add(code);
    }

    /** Letting go of this button will do nothing, because a menu had the press. */
    void take(int code) {
        taken.add(code);
    }

    public static boolean isDialogOpen() {
        for(Actor actor : GdxGame.getUiService().getStage().getActors())
            if(actor instanceof Dialog) return true;
        return false;
    }

    public void setPlayer(Player player) {
        this.player = player;
    }

    Player getPlayer() {
        return player;
    }

    public void setGameScreen(GameScreen gameScreen) {
        this.gameScreen = gameScreen;
    }

    public void toStage(Stage stage) {
        stage.addListener(this);
    }

    /** Called when the size of the screen changes. */
    public void resize() { }

}
