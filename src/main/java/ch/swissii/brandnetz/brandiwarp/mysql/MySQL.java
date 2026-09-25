package ch.swissii.brandnetz.brandiwarp.mysql;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import org.bukkit.plugin.Plugin;

import ch.swissii.brandnetz.brandicore.external.db.BrandiSql;
import ch.swissii.brandnetz.brandiwarp.BrandiWarp;

/**
 * Keine JDBC-URL / Credentials / Pool in BrandiWarp.
 * Connection kommt ausschliesslich ueber BrandiCore (BrandiSql).
 */
public class MySQL extends Database {
    private final Plugin plugin;
    private Connection connection;
    private boolean schemaInitialized;

    public MySQL(final Plugin plugin) {
        this.plugin = plugin;
        this.connection = null;
    }

    public Connection openConnection() {
        try {
            this.connection = BrandiSql.getConnection(this.plugin);
            if (!this.schemaInitialized) {
                BrandiWarp warpPlugin = (BrandiWarp) this.plugin;
                String configured = warpPlugin.getSettings() == null
                        ? null
                        : warpPlugin.getSettings().getString("db.warp_table");
                String table = configured == null || configured.isBlank() ? "brandiwarp_warps" : configured;
                if (!table.matches("[A-Za-z0-9_]+")) {
                    throw new SQLException("Ungültiger Warp-Tabellenname: " + table);
                }
                try (Statement statement = this.connection.createStatement()) {
                    statement.executeUpdate("CREATE TABLE IF NOT EXISTS `" + table + "` ("
                            + "id BIGINT NOT NULL AUTO_INCREMENT, warpName VARCHAR(64) NOT NULL, "
                            + "status VARCHAR(32) NOT NULL DEFAULT '99999', playerUUID VARCHAR(36) NOT NULL, "
                            + "X DOUBLE NOT NULL, Y DOUBLE NOT NULL, Z DOUBLE NOT NULL, "
                            + "YAW FLOAT NOT NULL, PITCH FLOAT NOT NULL, world VARCHAR(191) NOT NULL, "
                            + "public BOOLEAN NOT NULL DEFAULT FALSE, server VARCHAR(64) NOT NULL DEFAULT '', "
                            + "player_name VARCHAR(16) NOT NULL DEFAULT '', welcome_text TEXT NULL, "
                            + "PRIMARY KEY (id), UNIQUE KEY uq_warp_name (warpName)) "
                            + "ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
                }
                this.schemaInitialized = true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            this.connection = null;
        }
        return this.connection;
    }

    @Override
    public boolean checkConnection() {
        return this.connection != null;
    }

    @Override
    public boolean isConnected() {
        try {
            return this.connection != null && !this.connection.isClosed();
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public Connection getConnection() {
        if (this.isConnected()) {
            return this.connection;
        }
        return this.openConnection();
    }

    @Override
    public void closeConnection() {
        if (this.connection != null) {
            try {
                this.connection.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }
}
