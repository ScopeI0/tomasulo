package com.micro.tomasulo;

public class Instruction {
    public final String op; // Operation
    public final String reg; // Destination register
    public final String J; // Left operand register
    public final String K; // Right operand register
    public int iter = 1; // Current Iteration

    public Instruction(String op, String reg, String J, String K) {
        this.op = op;
        this.reg = reg;
        this.J = J;
        this.K = K;
    }

    public Instruction(Instruction previous, int iter) {
        this(previous.op, previous.reg, previous.J, previous.K);
        this.iter = iter;
    }

    public static Instruction of(String... fields) {
        return new Instruction(fields[0], fields[1], fields[2], fields.length == 4 ? fields[3] : null);
    }

    public String toString() {
        return "{" +
                "op=" + op +
                ", reg=" + reg +
                ", J=" + J +
                ", K=" + K +
                ", iter=" + iter +
                "}";
    }
}
