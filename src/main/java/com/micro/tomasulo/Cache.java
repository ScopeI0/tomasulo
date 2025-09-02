package com.micro.tomasulo;

import java.nio.ByteBuffer;
import java.util.ArrayList;

public class Cache {
    private final byte[] memory; // Pointer to main memory
    private final int blockSize;
    public final int missPenalty;
    private final CacheLine[] lines;
    public final ArrayList<Integer> fetching = new ArrayList<>();

    public Cache(byte[] memory, int cacheSize, int blockSize, int missPenalty) {
        this.memory = memory;
        this.blockSize = blockSize;
        this.missPenalty = missPenalty;

        this.lines = new CacheLine[cacheSize / blockSize];
        for (int i = 0; i < this.lines.length; i++) this.lines[i] = new CacheLine(blockSize);
    }

    public byte[] get(int memoryAddress, int byteCount, int delay) {
        int lineAddress, lineTag;
        CacheLine line;

        int offset, length, index = 0;
        byte[] batch = new byte[byteCount];
        boolean full = true;

        while (byteCount > 0) {
            lineAddress = (memoryAddress / blockSize) % lines.length;
            lineTag = memoryAddress / (blockSize * lines.length);

            offset = memoryAddress % blockSize;
            length = Math.min(blockSize - offset, byteCount);

            // System.out.println("\t\tCACHE DEBUG |\tmem@:\t" + memoryAddress + "\tline@:\t"+ lineAddress + "\tlineT:\t" + lineTag);
            // System.out.println("\t\tCACHE DEBUG |\toffset:\t"+ offset + "\tlength:\t" + length + "\tindex:\t" + index);

            line = lines[lineAddress];
            if (line.tag == lineTag) {
                System.arraycopy(line.block, offset, batch, index, length);
            } else {
                line.reserve(lineTag, delay);
                fetching.add(lineAddress);
                if (scan(line)) System.arraycopy(line.block, offset, batch, index, length);
                else full = false;
            }

            memoryAddress += length;
            byteCount -= length;
            index += length;
        }

        return full ? batch : null;
    }

    public boolean scan(CacheLine line) {
        if (line.remCycles >= 0) return false;

        System.arraycopy(memory, memory.length * line.nextTag + line.address * blockSize, line.block, 0, blockSize);
        line.tag = line.nextTag;
        fetching.remove(line.address);
        return true;
    }

    public void cycle() {
        for (Integer index : new ArrayList<>(fetching)) {
            CacheLine line = lines[index];
            line.remCycles--;
            if (!scan(line)) System.out.println("\tFetching cache line " + line);
        }
    }

    public static void main(String[] args) {
        byte[] memory = new byte[1024];
        float insert = 10.0f;
        System.arraycopy(ByteBuffer.allocate(4).putFloat(insert).array(), 0, memory, 0, 4);

        Cache cache = new Cache(memory, 64, 4, 2);
        byte[] miss = cache.get(0, 12, 0);
        for (int i = 0; i < 3; i++) {
            cache.cycle();
        }

        byte[] hit = cache.get(0, 12, 0);
        float value = ByteBuffer.wrap(hit).getFloat();
        System.out.println(value);
    }
}
