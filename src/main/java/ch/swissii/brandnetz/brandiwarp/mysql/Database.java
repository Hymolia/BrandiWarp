package ch.swissii.brandnetz.brandiwarp.mysql;

import java.sql.Connection;

public abstract class Database {
    protected Database() {
    }

    public abstract Connection openConnection();

    public abstract boolean checkConnection();

    public abstract boolean isConnected();

    public abstract Connection getConnection();

    public abstract void closeConnection();
}
