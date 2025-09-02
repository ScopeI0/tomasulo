package com.micro.tomasulo;

public class StoreSlot extends Slot {
    public int address; // Memory address
    public double V; // Ready literal data to store
    public String Q; // Awaited tag

    public StoreSlot(String tag) {
        super(tag);
    }

    public void store(String op, int address, double V, String Q, int remCycles) {
        if (busy) {
            throw new Error("Store Slot " + tag + " is busy, can't load");
        }

        this.occupy(op, remCycles);
        this.address = address;
        this.V = V;
        this.Q = Q;
    }

    public String toString() {
        return "{" +
                "tag=" + tag +
                ", busy=" + busy + ", ex=" + ex +
                ", address=" + address +
                ", V=" + V +
                ", Q=" + Q +
                ", remCycles=" + remCycles +
                "}";
    }
}
