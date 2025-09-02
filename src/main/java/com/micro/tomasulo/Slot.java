package com.micro.tomasulo;

public abstract class Slot {
    public String op; // Operation
    public final String tag;
    public boolean busy, ex; // Not overwrite-able, Executing
    public int remCycles; // Remaining execution cycles

    public Slot(String tag) {
        this.tag = tag;
    }

    public void occupy(String op, int remCycles) {
        this.busy = true; this.ex = false;
        this.op = op;
        this.remCycles = remCycles;
    }

    public String toString() {
        return "{" +
                "tag=" + tag +
                ", busy=" + busy + ", ex=" + ex +
                ", remCycles=" + remCycles +
                "}";
    }
}
