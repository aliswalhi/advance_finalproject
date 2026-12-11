package com.hotelhub.factory;

import com.hotelhub.exception.HotelException;
import com.hotelhub.model.Room;
import com.hotelhub.model.RoomStatus;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class RoomLoader {
    private final Map<String, RoomFactory> factories;

    public RoomLoader(Map<String, RoomFactory> factories) {
        this.factories = Map.copyOf(factories);
    }

    public List<Room> load(Path path) throws IOException {
        try (var reader = Files.newBufferedReader(path)) {
            return load(reader);
        }
    }

    public List<Room> load(Reader source) throws IOException {
        BufferedReader reader = new BufferedReader(source);
        List<Room> rooms = new ArrayList<>();
        Set<String> numbers = new HashSet<>();
        int lineNumber = 0;
        String line;
        while ((line = reader.readLine()) != null) {
            lineNumber++;
            line = line.strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }

            try {
                Room room = parseRoom(line);
                if (!numbers.add(room.number())) {
                    throw new HotelException("Duplicate room number " + room.number() + ".");
                }
                rooms.add(room);
            } catch (HotelException | IllegalArgumentException e) {
                throw new HotelException("rooms.txt line " + lineNumber + ": " + e.getMessage(), e);
            }
        }
        return List.copyOf(rooms);
    }

    private Room parseRoom(String line) {
        String[] fields = line.split(";", -1);
        if (fields.length < 2 || fields.length > 3) {
            throw new HotelException("Expected TYPE;NUMBER[;STATUS].");
        }
        String type = fields[0].strip().toUpperCase(Locale.ROOT);
        RoomFactory factory = factories.get(type);
        if (factory == null) {
            throw new HotelException("Unknown room type " + type + ".");
        }

        RoomStatus status = RoomStatus.AVAILABLE;
        if (fields.length == 3) {
            status = RoomStatus.valueOf(fields[2].strip().toUpperCase(Locale.ROOT));
        }
        return factory.create(fields[1], status);
    }
}
