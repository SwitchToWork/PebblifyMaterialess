package app.exteraless.components;

/** The selected left composer action is local to the current chat. */
public final class ComposerActionState {
    public enum Action { ATTACH, BOT, TOGGLE_SILENT }

    private boolean botAvailable;
    private boolean channelAvailable;
    private boolean attachmentSelected;

    public void configure(boolean bot, boolean channel) {
        // Availability can disappear between two bot-info updates. Only setDialogId resets the choice.
        botAvailable = bot;
        channelAvailable = channel;
    }

    public Action primary() {
        return botAvailable && !attachmentSelected ? Action.BOT : Action.ATTACH;
    }

    public Action alternate() {
        if (botAvailable) return attachmentSelected ? Action.BOT : Action.ATTACH;
        return channelAvailable ? Action.TOGGLE_SILENT : null;
    }

    public Action selectAlternate() {
        Action action = alternate();
        if (action == Action.ATTACH || action == Action.BOT) attachmentSelected = action == Action.ATTACH;
        return action;
    }

    public void reset() {
        attachmentSelected = false;
    }
}
