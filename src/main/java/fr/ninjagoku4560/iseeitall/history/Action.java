package fr.ninjagoku4560.iseeitall.history;

/** Kind of event stored in the history. The enum name is what is saved in the database: never rename a constant. */
public enum Action {
    BREAK("broke"),
    HIT("hit"),
    USE_ITEM("used"),
    USE_BLOCK("opened"),
    USE_ENTITY("interacted with"),
    SLEEP_START("started sleeping"),
    SLEEP_STOP("stopped sleeping"),
    CONTAINER_TAKE("took"),
    CONTAINER_PUT("put"),
    XRAY_ALERT("triggered an X-ray alert:");

    private final String verb;

    Action(String verb) {
        this.verb = verb;
    }

    /** Past-tense verb used in logs and lookup results, e.g. "Steve broke minecraft:stone". */
    public String verb() {
        return verb;
    }
}
