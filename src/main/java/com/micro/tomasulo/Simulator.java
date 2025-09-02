package com.micro.tomasulo;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Set;

public class Simulator {
    private static final Set<String> addersOPs = Set.of("DADDI", "DSUBI", "ADD.D", "ADD.S", "SUB.D", "SUB.S");
    private static final Set<String> multipliersOPs = Set.of("MUL.D", "MUL.S", "DIV.D", "DIV.S");
    private static final Set<String> loadOPs = Set.of("LW", "LD", "L.S", "L.D");
    private final Set<String> storeOPs = Set.of("SW", "SD", "S.S", "S.D");
    private final Set<String> branchOPs = Set.of("BNE", "BEQ");

    private final Configuration config;
    private final InstructionQueue instructionQueue;
    private int cycle = 1;

    private final byte[] memory;
    private final Cache cache;
    private final RegisterFile registerFile = new RegisterFile();
    private final DataBus commonDB = new DataBus();

    private final ReservationSlot[] addersRS;
    private final ReservationSlot[] multipliersRS;
    private final LoadSlot[] loadBF;
    private final StoreSlot[] storeBF;

    public Simulator(String config, String instructions, int memory) throws IOException {
        this.config = Configuration.of(config);
        System.out.println(this.config + "\n");

        this.instructionQueue = InstructionQueue.of(instructions);
        System.out.println(this.instructionQueue + "\n");

        this.memory = new byte[memory];
        this.config.memory.forEach((address, value) -> System.arraycopy(ByteBuffer.allocate(8).putDouble(value).array(), 0, this.memory, Integer.parseInt(address), 8));
        System.out.println("Loaded memory values");

        HashMap<String, Integer> cacheConfig = this.config.cache;
        this.cache = new Cache(this.memory, cacheConfig.get("cacheSize"), cacheConfig.get("blockSize"), cacheConfig.get("missPenalty"));
        System.out.println("Initialized cache");

        this.config.registerFile.forEach((register, data) -> {
            this.registerFile.tags.put(register, (String) data.get("tag"));
            this.registerFile.values.put(register, Double.parseDouble(data.get("value").toString()));
        });
        System.out.println("Loaded register file values");

        int length, i;

        length = this.config.reservationStations.get("adders");
        this.addersRS = new ReservationSlot[length];
        for (i = 1; i <= length; i++) {
            this.addersRS[i - 1] = new ReservationSlot("A" + i);
        }
        System.out.println("Prepared adders reservation station");

        length = this.config.reservationStations.get("multipliers");
        this.multipliersRS = new ReservationSlot[length];
        for (i = 1; i <= length; i++) {
            this.multipliersRS[i - 1] = new ReservationSlot("M" + i);
        }
        System.out.println("Prepared multipliers reservation station");

        length = this.config.buffers.get("load");
        this.loadBF = new LoadSlot[length];
        for (i = 1; i <= length; i++) {
            this.loadBF[i - 1] = new LoadSlot("L" + i);
        }
        System.out.println("Prepared load buffers");

        length = this.config.buffers.get("store");
        this.storeBF = new StoreSlot[length];
        for (i = 1; i <= length; i++) {
            this.storeBF[i - 1] = new StoreSlot("S" + i);
        }
        System.out.println("Prepared store buffers");

        System.out.println("Simulator initialization complete\n");
    }

    private void issue() {
        Instruction instruction = instructionQueue.peek();
        if (instruction == null) return;

        String op = instruction.op;
        boolean issued = false;

        boolean adderOP = addersOPs.contains(op);
        if (adderOP || multipliersOPs.contains(op)) {
            ReservationSlot[] targetRS = adderOP ? addersRS : multipliersRS;
            for (ReservationSlot slot : targetRS) {
                if (slot.busy) continue;

                String J = instruction.J;
                String Qj; double Vj;
                if (J.startsWith("#")) {
                    Qj = null;
                    Vj = Double.parseDouble(J.substring(1));
                }
                else {
                    Qj = registerFile.tags.get(J);
                    Vj = Qj == null ? registerFile.values.get(J) : 0.0;
                }

                String K = instruction.K;
                String Qk; double Vk;
                if (K.startsWith("#")) {
                    Qk = null;
                    Vk = Double.parseDouble(K.substring(1));
                } else {
                    Qk = registerFile.tags.get(K);
                    Vk = Qk == null ? registerFile.values.get(K) : 0.0;
                }

                slot.reserve(op, Vj, Vk, Qj, Qk, config.operations.get(op));
                registerFile.tags.put(instruction.reg, slot.tag);
                instructionQueue.pop();
                issued = true;
                break;
            }
        }

        else if (loadOPs.contains(op)) {
            for (LoadSlot slot: loadBF){
                if (slot.busy) continue;

                int offset = Integer.parseInt(instruction.J);
                double base = registerFile.values.getOrDefault(instruction.K, 0.0);

                slot.load(op, (int) base + offset, config.cache.get("hitLatency"));
                registerFile.tags.put(instruction.reg, slot.tag);
                instructionQueue.pop();
                issued = true;
                break;
            }
        }

        else if (storeOPs.contains(op)) {
            for(StoreSlot slot: storeBF) {
                if (slot.busy) continue;

                String src = instruction.reg;
                String Q; double V;
                Q = registerFile.tags.get(src);
                V = Q == null ? registerFile.values.get(src) : 0.0;

                int offset = Integer.parseInt(instruction.J);
                double base = registerFile.values.getOrDefault(instruction.K, 0.0);

                slot.store(op, (int) base + offset, V, Q, config.cache.get("hitLatency"));
                instructionQueue.pop();
                issued = true;
                break;
            }
        }

        else if (branchOPs.contains(op)) {
            String J = instruction.reg;
            double Vj;
            if (registerFile.tags.get(J) == null) Vj = registerFile.values.get(J);
            else return;

            String K = instruction.J;
            double Vk;
            if (registerFile.tags.get(K) == null) Vk = registerFile.values.get(K);
            else return;

            if (switch (op) {
                case "BEQ" -> Vj == Vk;
                case "BNE" -> Vj != Vk;
                default -> throw new Error("Unrecognized operation " + op);
            }) instructionQueue.branch(Integer.parseInt(instruction.K));
            else instructionQueue.pop();

            // DO NOT POP
            issued = true;
        }

        if (issued) System.out.println("\tIssued instruction " + instruction);
        else System.out.println("\tStalling instruction " + instruction);
    }

    public void execute() {
        int addersEX = 0, multipliersEX = 0, loadEX = 0, storeEX = 0, limit;

        // Executing & Broadcast Sector - Decrement The Remaining Execution Cycles
        for (ReservationSlot slot : addersRS) {
            if (!slot.busy || !slot.ex) continue; // Over-writable, obsolete
            addersEX++;
            if (--slot.remCycles >= 0) { System.out.println("\tExecuting slot " + slot); continue; }
            if (commonDB.busy) { System.out.println("\tStalling slot " + slot); continue; }

            // Write-Back
            double Vj = slot.Vj, Vk = slot.Vk;
            double result = switch (slot.op) {
                case "DADDI", "ADD.D", "ADD.S" -> Vj + Vk;
                case "DSUBI", "SUB.D", "SUB.S" -> Vj - Vk;
                default -> throw new Error("Unrecognized operation " + slot.op);
            };

            commonDB.broadcast(slot.tag, result);
            slot.busy = false;
            addersEX--;
        }

        for (ReservationSlot slot : multipliersRS) {
            if (!slot.busy || !slot.ex) continue; // Over-writable, obsolete
            multipliersEX++;
            if (--slot.remCycles >= 0) { System.out.println("\tExecuting slot " + slot); continue; }
            if (commonDB.busy) { System.out.println("\tStalling slot " + slot); continue; }

            // Write-Back
            double Vj = slot.Vj, Vk = slot.Vk;
            double result = switch (slot.op) {
                case "MUL.S", "MUL.D" -> Vj * Vk;
                case "DIV.S", "DIV.D" -> Vj / Vk;
                default -> throw new Error("Unrecognized operation " + slot.op);
            };

            commonDB.broadcast(slot.tag, result);
            slot.busy = false;
            multipliersEX--;
        }

        for (LoadSlot slot : loadBF) {
            if (!slot.busy || !slot.ex) continue; // Over-writable, obsolete
            loadEX++;
            if (--slot.remCycles >= 0) { System.out.println("\tExecuting slot " + slot); continue; }
            if (commonDB.busy) { System.out.println("\tStalling slot " + slot); continue; }

            // Write-Back
            String op = slot.op; int length = op.length();
            int batch = switch (op.charAt(length - 1)) {
                case 'S', 'W' -> 4;
                case 'D' -> 8;
                default -> throw new Error("Unrecognized operation suffix " + op);
            };

            byte[] value = cache.get(slot.address, batch, slot.remCycles += cache.missPenalty);
            if (value == null) {
                System.out.println("\tCache miss by slot " + slot);
                continue;
            }

            double result = op.charAt(length - 2) == '.' ?
                    ByteBuffer.wrap(value).getDouble() : ByteBuffer.wrap(value).getInt();

            commonDB.broadcast(slot.tag, Math.round(result * 100) / 100D);
            slot.busy = false;
            loadEX--;
        }

        for (StoreSlot slot : storeBF) {
            if (!slot.busy || !slot.ex) continue; // Over-writable, obsolete
            storeEX++;
            if (--slot.remCycles >= 0) { System.out.println("\tExecuting slot " + slot); continue; }
            if (commonDB.busy) { System.out.println("\tStalling slot " + slot); continue; }

            // Write-Back
            double V = slot.V;
            byte[] result = switch (slot.op) {
                case "SW", "S.S" -> ByteBuffer.allocate(4).putFloat((float) V).array();
                case "SD", "S.D" -> ByteBuffer.allocate(8).putDouble(V).array();
                default -> throw new Error("Unrecognized operation " + slot.op);
            };

            System.arraycopy(result, 0, memory, slot.address, result.length);
            slot.busy = false;
            storeEX--;
            System.out.println("\tWrote " + slot.V + " to memory address " + slot.address);
        }

        // Staging & Write-Back Sector - Sync Dependencies & Prepare Eligible Instructions To Execute On The Next Cycle
        limit = config.functionalUnits.get("adders");
        for (ReservationSlot slot : addersRS) {
            if (commonDB.busy) { // Check if an awaited tag is available, obtain literal
                if (commonDB.tag.equals(slot.Qj)) {
                    slot.Qj = null;
                    slot.Vj = commonDB.value;
                }
                if (commonDB.tag.equals(slot.Qk)) {
                    slot.Qk = null;
                    slot.Vk = commonDB.value;
                }
            }

            if (addersEX >= limit || !slot.busy || slot.ex || slot.Qj != null || slot.Qk != null) continue;
            slot.ex = true; addersEX++;
            System.out.println("\tStaged slot " + slot + ", Currently executing " + addersEX + " adder slots");
        }

        limit = config.functionalUnits.get("multipliers");
        for (ReservationSlot slot : multipliersRS) {
            if (commonDB.busy) { // Check if an awaited tag is available, obtain literal
                if (commonDB.tag.equals(slot.Qj)) {
                    slot.Qj = null;
                    slot.Vj = commonDB.value;
                }
                if (commonDB.tag.equals(slot.Qk)) {
                    slot.Qk = null;
                    slot.Vk = commonDB.value;
                }
            }

            if (multipliersEX >= limit || !slot.busy || slot.ex || slot.Qj != null || slot.Qk != null) continue;
            slot.ex = true; multipliersEX++;
            System.out.println("\tStaged slot " + slot + ", Currently executing " + multipliersEX + " multiplier slots");
        }

        limit = config.functionalUnits.getOrDefault("memory", 1);
        for (LoadSlot slot : loadBF) {
            if (loadEX >= limit) break;
            if (!slot.busy || slot.ex) continue;

            slot.ex = true; loadEX++;
            System.out.println("\tStaged slot " + slot + ", Currently executing " + loadEX + " load slots");
        }

        limit = config.functionalUnits.getOrDefault("memory", 1);
        for (StoreSlot slot : storeBF) {
            if (commonDB.busy) { // Check if an awaited tag is available, obtain literal
                if (commonDB.tag.equals(slot.Q)) {
                    slot.Q = null;
                    slot.V = commonDB.value;
                }
            }

            if (storeEX >= limit || !slot.busy || slot.ex || slot.Q != null) continue;
            slot.ex = true; storeEX++;
            System.out.println("\tStaged slot " + slot + ", Currently executing " + storeEX + " store slots");
        }
    }

    public void sync() {
        if (commonDB.busy) {
            this.registerFile.tags.forEach((reg, tag) -> {
                if (commonDB.tag.equals(tag)) {
                    registerFile.values.put(reg, commonDB.value);
                    registerFile.tags.put(reg, null);
                    // System.out.println("\t\tREGISTERS DEBUG | Wrote " + commonDB.value + " to register " + reg);
                }
            });

            System.out.println("\tBroadcasting " + commonDB);

            commonDB.busy = false;
        }
    }

    public void cycle() {
        System.out.println("<Cycle " + cycle + ">");
        cache.cycle();
        issue();
        execute();
        sync();
        cycle++;
        System.out.println("- ".repeat(80) + "\n");
    }

    public static void main(String[] args) throws IOException {
        Simulator simulator = new Simulator("config.json", "instructions.txt", 1024);
        for (int i = 0; i < 40; i++) {
            simulator.cycle();
        }
    }
}

// Cache is directly accessed
// Cache block size is an exponent of the memory block size (1 * 2^x)

// TODO Show instruction & slot milestones
