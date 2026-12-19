package org.superclient.superClient.client.api;
@FunctionalInterface
public interface SuperClientEntrypoint {
    void onInitializeSuperClient(SuperClientAPI api);
}
