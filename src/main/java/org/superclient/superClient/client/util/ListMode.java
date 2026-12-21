package org.superclient.superClient.client.util;

public enum ListMode {
    WHITELIST,
    BLACKLIST;

    public boolean allows(boolean inList) {
        return this == WHITELIST ? inList : !inList;
    }
}
