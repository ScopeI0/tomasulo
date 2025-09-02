package com.micro.tomasulo;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URL;
import java.util.HashMap;



public class Configuration {
    private static final ObjectMapper mapper = new ObjectMapper();

    public final HashMap<String, Integer> memory; // {address: value }
    public final HashMap<String, Integer> cache; // {cacheSize, blockSize, hitLatency, missPenalty}
    public final HashMap<String, HashMap<String, Object>> registerFile; // {register: {tag, value}}

    public final HashMap<String, Integer> operations; // {operation: latency}
    public final HashMap<String, Integer> functionalUnits; // {unit: amount}
    public final HashMap<String, Integer> reservationStations; // {station: size}
    public final HashMap<String, Integer> buffers; // {buffer: size}

    public Configuration() {
        this.memory = new HashMap<>();
        this.cache = new HashMap<>();
        this.registerFile = new HashMap<>();
        this.operations = new HashMap<>();
        this.functionalUnits = new HashMap<>();
        this.reservationStations = new HashMap<>();
        this.buffers = new HashMap<>();
    }

    public static Configuration of() throws IOException {
        return Configuration.of("config.json");
    }

    public static Configuration of(String name) throws IOException {
        return Configuration.of(Configuration.class.getResource(name));
    }

    public static Configuration of(URL name) throws IOException {
        return Configuration.mapper.readValue(name, Configuration.class);
    }

    public String toString() {
        return "Configuration {" +
                "\n\tmemory: " + memory +
                "\n\tcache: " + cache +
                "\n\tregisterFile: " + registerFile +
                "\n\toperations: " + operations +
                "\n\tfunctionalUnits: " + functionalUnits +
                "\n\treservationStations: " + reservationStations +
                "\n\tbuffers: " + buffers +
                "\n}";
    }

    public static void main(String[] args) throws IOException {
        Configuration config = Configuration.of();
        System.out.println(config);
    }
}
