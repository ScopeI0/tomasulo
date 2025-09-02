package com.micro.tomasulo;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

public class InstructionQueue extends LinkedList<Instruction> {
    private final Instruction[] original;
    private int index;

    public InstructionQueue(Instruction[] instructions) {
        this.original = instructions;
        this.addAll(List.of(instructions));
    }

    public void branch(int line) {
        if (this.isEmpty()) return;
        int iter = this.pop().iter + 1;

        while (index >= line) {
            Instruction previous = original[--index];
            Instruction next = new Instruction(previous, iter);
            this.addFirst(next);
            // System.out.println("\t\tBRANCH DEBUG | Added instruction " + next);
        }
    }

    public static InstructionQueue of() {
        return InstructionQueue.of("instructions.txt");
    }

    public static InstructionQueue of(String name) {
        String file = Objects.requireNonNull(InstructionQueue.class.getResource(name)).getFile();

        try (
                BufferedReader reader = new BufferedReader(new FileReader(file))
                ) {
            Instruction[] instructions = reader.lines()
                    .map(line -> line.split("[ ,()]+"))
                    .map(Instruction::of)
                    .toArray(Instruction[]::new);

            return new InstructionQueue(instructions);

        } catch (IOException e) {
            throw new Error("Failed to read instructions file " + name);
        }
    }

    public Instruction pop() {
        index++;
        return super.pop();
    }

    public String toString() {
        return String.join("\n", Stream.of(original)
                .map(Instruction::toString)
                .toArray(String[]::new));
    }

    public static void main(String[] args) {
        InstructionQueue queue = InstructionQueue.of();
        System.out.println(queue);
    }
}
