package com.cloudxmc.cloudcape.client.net;

public record CapeInfo(String id, String name, String capeHash, String elytraHash) {
    public boolean hasElytra() { return !elytraHash.isEmpty(); }
}
