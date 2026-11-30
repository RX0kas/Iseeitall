package fr.ninjagoku4560.iseeitall.history;

import fr.ninjagoku4560.iseeitall.Iseeitall;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * SQLite storage for the history.
 * <p>
 * All database access happens on a single background thread so the server tick is never blocked:
 * {@link #record} only queues the event, and the queue is written in one transaction every second.
 * Queries run on the same thread after flushing the queue, so they always see every recorded event.
 */
public final class HistoryDatabase {
    private static final int SCHEMA_VERSION = 1;

    private static final String INSERT = "INSERT INTO events "
            + "(time, player_uuid, player_name, action, target, amount, dimension, x, y, z) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private final Connection connection;
    private final ScheduledExecutorService executor;
    private final ConcurrentLinkedQueue<HistoryEvent> pending = new ConcurrentLinkedQueue<>();

    private HistoryDatabase(Connection connection) {
        this.connection = connection;
        this.executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "ISIA-History");
            thread.setDaemon(true);
            return thread;
        });
    }

    public static HistoryDatabase open(Path file) throws IOException, SQLException {
        Files.createDirectories(file.toAbsolutePath().getParent());

        SQLiteConfig config = new SQLiteConfig();
        config.setJournalMode(SQLiteConfig.JournalMode.WAL);
        config.setSynchronous(SQLiteConfig.SynchronousMode.NORMAL);
        // Uses the data source directly: DriverManager does not see drivers loaded by the Fabric class loader.
        SQLiteDataSource dataSource = new SQLiteDataSource(config);
        dataSource.setUrl("jdbc:sqlite:" + file.toAbsolutePath());

        Connection connection = dataSource.getConnection();
        try {
            migrate(connection);
        } catch (SQLException e) {
            connection.close();
            throw e;
        }

        HistoryDatabase database = new HistoryDatabase(connection);
        database.executor.scheduleWithFixedDelay(database::flushSafely, 1, 1, TimeUnit.SECONDS);
        return database;
    }

    private static void migrate(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            int version;
            try (ResultSet result = statement.executeQuery("PRAGMA user_version")) {
                version = result.next() ? result.getInt(1) : 0;
            }
            if (version > SCHEMA_VERSION) {
                throw new SQLException("The history database was created by a newer version of ISIA (schema " + version + ")");
            }
            if (version < 1) {
                statement.executeUpdate("""
                        CREATE TABLE IF NOT EXISTS events (
                            id          INTEGER PRIMARY KEY AUTOINCREMENT,
                            time        INTEGER NOT NULL,
                            player_uuid TEXT,
                            player_name TEXT    NOT NULL COLLATE NOCASE,
                            action      TEXT    NOT NULL,
                            target      TEXT,
                            amount      INTEGER,
                            dimension   TEXT    NOT NULL,
                            x           INTEGER NOT NULL,
                            y           INTEGER NOT NULL,
                            z           INTEGER NOT NULL
                        )""");
                statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_events_player_time ON events (player_name, time)");
                statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_events_location ON events (dimension, x, z, y)");
                statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_events_time ON events (time)");
                statement.executeUpdate("PRAGMA user_version = 1");
            }
        }
    }

    /** Queues an event. Thread-safe and non-blocking. */
    public void record(HistoryEvent event) {
        pending.add(event);
    }

    /** Runs the query in the background. The future completes on the database thread. */
    public CompletableFuture<HistoryPage> query(HistoryQuery query) {
        return CompletableFuture.supplyAsync(() -> {
            flushSafely();
            try {
                return runQuery(query);
            } catch (SQLException e) {
                throw new IllegalStateException("History query failed", e);
            }
        }, executor);
    }

    /** Writes what is left in the queue and closes the database. Blocks up to 10 seconds. */
    public void close() {
        executor.execute(() -> {
            flushSafely();
            try {
                connection.close();
            } catch (SQLException e) {
                Iseeitall.LOGGER.error("Could not close the history database", e);
            }
        });
        executor.shutdown();
        try {
            if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
                Iseeitall.LOGGER.warn("The history database took too long to close, the last events may be lost");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void flushSafely() {
        if (pending.isEmpty()) {
            return;
        }
        List<HistoryEvent> batch = new ArrayList<>();
        HistoryEvent event;
        while ((event = pending.poll()) != null) {
            batch.add(event);
        }
        try {
            insert(batch);
        } catch (SQLException e) {
            Iseeitall.LOGGER.error("Could not save {} history event(s)", batch.size(), e);
        }
    }

    private void insert(List<HistoryEvent> batch) throws SQLException {
        connection.setAutoCommit(false);
        try (PreparedStatement statement = connection.prepareStatement(INSERT)) {
            for (HistoryEvent event : batch) {
                statement.setLong(1, event.time());
                statement.setString(2, event.playerUuid() == null ? null : event.playerUuid().toString());
                statement.setString(3, event.playerName());
                statement.setString(4, event.action().name());
                statement.setString(5, event.target());
                if (event.amount() == null) {
                    statement.setNull(6, Types.INTEGER);
                } else {
                    statement.setInt(6, event.amount());
                }
                statement.setString(7, event.dimension());
                statement.setInt(8, event.x());
                statement.setInt(9, event.y());
                statement.setInt(10, event.z());
                statement.addBatch();
            }
            statement.executeBatch();
            connection.commit();
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    /** Who broke blocks in the area, most active first (top 20), with the ores they broke. */
    public CompletableFuture<List<MiningSummary>> miningSummary(HistoryQuery area) {
        return CompletableFuture.supplyAsync(() -> {
            flushSafely();
            try {
                return runMiningSummary(area.withAction(Action.BREAK).withPlayer(null));
            } catch (SQLException e) {
                throw new IllegalStateException("Mining summary failed", e);
            }
        }, executor);
    }

    /** Builds the WHERE clause for the query filters, adding the values to bind to parameters. */
    private static String where(HistoryQuery query, List<Object> parameters) {
        StringBuilder where = new StringBuilder(" WHERE time >= ?");
        parameters.add(query.since());

        if (query.playerName() != null) {
            where.append(" AND player_name = ?");
            parameters.add(query.playerName());
        }
        if (query.action() != null) {
            where.append(" AND action = ?");
            parameters.add(query.action().name());
        }
        if (query.dimension() != null) {
            where.append(" AND dimension = ? AND x BETWEEN ? AND ? AND z BETWEEN ? AND ? AND y BETWEEN ? AND ?");
            parameters.add(query.dimension());
            parameters.add(query.center().getX() - query.radius());
            parameters.add(query.center().getX() + query.radius());
            parameters.add(query.center().getZ() - query.radius());
            parameters.add(query.center().getZ() + query.radius());
            parameters.add(query.center().getY() - query.radius());
            parameters.add(query.center().getY() + query.radius());
        }
        return where.toString();
    }

    private List<MiningSummary> runMiningSummary(HistoryQuery query) throws SQLException {
        List<Object> parameters = new ArrayList<>();
        String where = where(query, parameters);

        // Players, most blocks first
        Map<String, long[]> totals = new LinkedHashMap<>(); // name -> {blocks, lastTime}
        String sql = "SELECT player_name, COUNT(*), MAX(time) FROM events" + where
                + " GROUP BY player_name ORDER BY COUNT(*) DESC LIMIT 20";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, parameters);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    totals.put(result.getString(1), new long[]{result.getLong(2), result.getLong(3)});
                }
            }
        }

        // Ores per player, most first
        Map<String, Map<String, Integer>> ores = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        String oreSql = "SELECT player_name, target, COUNT(*) FROM events" + where
                + " AND (target LIKE '%\\_ore' ESCAPE '\\' OR target = 'minecraft:ancient_debris')"
                + " GROUP BY player_name, target ORDER BY COUNT(*) DESC";
        try (PreparedStatement statement = connection.prepareStatement(oreSql)) {
            bind(statement, parameters);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    ores.computeIfAbsent(result.getString(1), name -> new LinkedHashMap<>())
                            .put(result.getString(2), result.getInt(3));
                }
            }
        }

        List<MiningSummary> summaries = new ArrayList<>();
        totals.forEach((name, values) -> summaries.add(
                new MiningSummary(name, (int) values[0], values[1], ores.getOrDefault(name, Map.of()))));
        return summaries;
    }

    private HistoryPage runQuery(HistoryQuery query) throws SQLException {
        List<Object> parameters = new ArrayList<>();
        String where = where(query, parameters);

        int total;
        try (PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM events" + where)) {
            bind(statement, parameters);
            try (ResultSet result = statement.executeQuery()) {
                total = result.next() ? result.getInt(1) : 0;
            }
        }

        List<HistoryEvent> events = new ArrayList<>();
        String sql = "SELECT time, player_uuid, player_name, action, target, amount, dimension, x, y, z FROM events"
                + where + " ORDER BY time DESC, id DESC LIMIT ? OFFSET ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            List<Object> pageParameters = new ArrayList<>(parameters);
            pageParameters.add(HistoryQuery.PAGE_SIZE);
            pageParameters.add((query.page() - 1) * HistoryQuery.PAGE_SIZE);
            bind(statement, pageParameters);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    events.add(readEvent(result));
                }
            }
        }
        return new HistoryPage(events, total, query.page());
    }

    private static void bind(PreparedStatement statement, List<Object> parameters) throws SQLException {
        for (int i = 0; i < parameters.size(); i++) {
            statement.setObject(i + 1, parameters.get(i));
        }
    }

    private static HistoryEvent readEvent(ResultSet result) throws SQLException {
        String uuid = result.getString("player_uuid");
        int amount = result.getInt("amount");
        Integer nullableAmount = result.wasNull() ? null : amount;
        Action action;
        try {
            action = Action.valueOf(result.getString("action"));
        } catch (IllegalArgumentException e) {
            throw new SQLException("Unknown action in the history: " + result.getString("action"), e);
        }
        return new HistoryEvent(
                result.getLong("time"),
                uuid == null ? null : UUID.fromString(uuid),
                result.getString("player_name"),
                action,
                result.getString("target"),
                nullableAmount,
                result.getString("dimension"),
                result.getInt("x"),
                result.getInt("y"),
                result.getInt("z"));
    }
}
