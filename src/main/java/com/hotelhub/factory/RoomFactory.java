package com.hotelhub.factory;

import com.hotelhub.model.Room;
import com.hotelhub.model.RoomStatus;

public abstract class RoomFactory {
    public abstract Room create(String number, RoomStatus status);
}
