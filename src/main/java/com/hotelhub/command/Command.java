package com.hotelhub.command;

public interface Command {
    void execute();
    void undo();
    String description();
}
