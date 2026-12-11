package com.hotelhub.command;

import com.hotelhub.exception.UndoNotAllowedException;
import com.hotelhub.notification.AuditLog;
import java.util.ArrayDeque;
import java.util.Deque;

public final class CommandHistory {
    private final Deque<Command> undoStack = new ArrayDeque<>();
    private final Deque<Command> redoStack = new ArrayDeque<>();
    private final AuditLog audit;

    public CommandHistory(AuditLog audit) {
        this.audit = audit;
    }

    public synchronized void execute(Command command) {
        command.execute();
        undoStack.push(command);
        redoStack.clear();
        audit.record("EXECUTE " + command.description());
    }

    public synchronized void undo() {
        Command command = undoStack.peek();
        if (command == null) {
            throw new UndoNotAllowedException("There is nothing to undo.");
        }
        command.undo();
        undoStack.pop();
        redoStack.push(command);
        audit.record("UNDO " + command.description());
    }

    public synchronized void redo() {
        Command command = redoStack.peek();
        if (command == null) {
            throw new UndoNotAllowedException("There is nothing to redo.");
        }
        command.execute();
        redoStack.pop();
        undoStack.push(command);
        audit.record("REDO " + command.description());
    }
}
