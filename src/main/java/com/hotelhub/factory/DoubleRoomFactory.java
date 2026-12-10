package com.hotelhub.factory;

import com.hotelhub.model.DoubleRoom;
import com.hotelhub.model.Room;
import com.hotelhub.model.RoomStatus;

public final class DoubleRoomFactory extends RoomFactory {
    @Override
    public Room create(String number, RoomStatus status) {
        return new DoubleRoom(number, status);
    }
}
