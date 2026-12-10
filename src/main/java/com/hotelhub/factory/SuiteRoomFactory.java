package com.hotelhub.factory;

import com.hotelhub.model.SuiteRoom;
import com.hotelhub.model.Room;
import com.hotelhub.model.RoomStatus;

public final class SuiteRoomFactory extends RoomFactory {
    @Override
    public Room create(String number, RoomStatus status) {
        return new SuiteRoom(number, status);
    }
}
