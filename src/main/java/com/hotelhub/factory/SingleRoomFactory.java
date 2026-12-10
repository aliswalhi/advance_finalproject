package com.hotelhub.factory;

import com.hotelhub.model.SingleRoom;
import com.hotelhub.model.Room;
import com.hotelhub.model.RoomStatus;

public final class SingleRoomFactory extends RoomFactory {
    @Override
    public Room create(String number, RoomStatus status) {
        return new SingleRoom(number, status);
    }
}
