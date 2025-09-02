package com.micro.tomasulo;

public class ReservationSlot extends Slot {
    public double Vj, Vk; // Ready literal values
    public String Qj, Qk; // Awaited tags

    public ReservationSlot(String tag) {
        super(tag);
    }

    public void reserve(String op, double Vj, double Vk, String Qj, String Qk, int remCycles) {
        if (busy) {
            throw new Error("Reservation Slot " + tag + " is busy, can't reserve");
        }

        this.occupy(op, remCycles);
        this.Vj = Vj; this.Vk = Vk;
        this.Qj = Qj; this.Qk = Qk;
    }

    public String toString() {
        return "{" +
                "tag=" + tag  +
                ", busy=" + busy + ", ex=" + ex +
                ", op=" + op +
                ", Vj=" + Vj + ", Vk=" + Vk +
                ", Qj=" + Qj  + ", Qk=" + Qk +
                ", remCycles=" + remCycles +
                "}";
    }
}
