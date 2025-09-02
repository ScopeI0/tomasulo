package com.micro.tomasulo;

public class DataBus {
    public boolean busy;
    public String tag;
    public double value;

    public void broadcast(String tag, double value) {
        if (busy) {
            throw new Error("Data Bus is busy, can't broadcast");
        }

        this.tag = tag;
        this.value = value;
        this.busy = true;
    }

    public String toString() {
        return "{" +
                "busy=" + busy +
                ", tag=" + tag +
                ", value=" + value +
                "}";
    }
}
