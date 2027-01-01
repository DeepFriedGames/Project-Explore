package com.shdwfghtr.explore;

import com.badlogic.gdx.Gdx;

import java.util.Iterator;
import java.util.LinkedList;

/** Makes planets while the player is still choosing one, so that they can often land without a wait. One thread does
 *  it, one planet after another, and takes the one that was asked for last first. It ends when there's nothing left.
 *  Nothing is shared with the game but the rooms, which RoomFile reads one thread at a time. */
public class PlanetMaker implements Runnable {
    private final LinkedList<Runnable> waiting = new LinkedList<Runnable>();
    private Thread thread; //null while there's nothing to do

    /** Reads the room files ahead of the first planet. */
    public void readRooms() {
        add(new Runnable() {
            @Override
            public void run() {
                RoomFile.getGroup("", "start"); //reads the whole folder
            }
        });
    }

    /** Puts this planet first in line. Asking again is fine, as a loader only makes its planet once. */
    public void make(WorldLoader loader) {
        add(loader);
    }

    private synchronized void add(Runnable job) {
        waiting.remove(job);
        waiting.addFirst(job);
        if(thread != null) return;
        thread = new Thread(this, "planets");
        thread.setDaemon(true); //it mustn't keep a closed game running
        thread.start();
    }

    /** Forgets the planets that haven't been started. The one being made can't be stopped, and is finished.
     *  @param keep still to be made, or null */
    public synchronized void tossAllBut(WorldLoader keep) {
        for(Iterator<Runnable> jobs = waiting.iterator(); jobs.hasNext(); )
            if(jobs.next() != keep) jobs.remove();
    }

    private synchronized Runnable next() {
        if(!waiting.isEmpty()) return waiting.removeFirst();
        thread = null;
        return null;
    }

    @Override
    public void run() {
        for(Runnable job = next(); job != null; job = next())
            try {
                job.run();
            } catch(Throwable t) {
                //WorldLoader keeps it too, and the loading screen stops the game with it if the player goes there
                Gdx.app.error("PlanetMaker", "a planet couldn't be made", t);
            }
    }
}
