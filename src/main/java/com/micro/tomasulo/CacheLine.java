package com.micro.tomasulo;

public class CacheLine {
    public static int count = 0;

    public int tag = -1; // Memory size divided by Cache size
    public final Integer address; // Cache line address
    public byte[] block; // Stored data
    public int nextTag = -1; // Tag being fetched
    public int remCycles = -1; // Memory fetching cycles

    public CacheLine(int blockSize) {
        this.address = CacheLine.count++;
        this.block = new byte[blockSize];
    }

    public void reserve(int nextTag, int remCycles) {
        if (this.nextTag == nextTag) return;

        this.nextTag = nextTag;
        this.remCycles = remCycles;
    }

    public String toString() {
        return "{" +
                "address= " + address +
                ", tag=" + tag +
                ", nextTag=" + nextTag +
                ", remCycles=" + remCycles +
                "}";
    }
}
