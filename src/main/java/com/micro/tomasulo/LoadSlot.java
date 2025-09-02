package com.micro.tomasulo;

public class LoadSlot extends Slot {
    public int address; // Memory address

    public LoadSlot(String tag) {
        super(tag);
    }

    public void load(String op, int address, int remCycles) {
        if (busy) {
            throw new Error("Load Slot " + tag + " is busy, can't load");
        }

        this.occupy(op, remCycles);
        this.address = address;
    }

    public String toString() {
        return "{" +
                "tag=" + tag +
                ", busy=" + busy + ", ex=" + ex +
                ", address=" + address +
                ", remCycles=" + remCycles +
                "}";
    }
}
