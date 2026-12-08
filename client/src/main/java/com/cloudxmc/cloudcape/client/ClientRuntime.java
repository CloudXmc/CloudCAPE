package com.cloudxmc.cloudcape.client;

import com.cloudxmc.cloudcape.client.net.CapeClientNetwork;
import com.cloudxmc.cloudcape.client.net.CapeInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import com.mojang.blaze3d.platform.NativeImage;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class ClientRuntime {
    private static final int HELLO = 1, SELECT = 2, WATCH = 3, IMAGE_REQUEST = 4, UPLOAD_LINK = 5;
    private static final int CATALOG = 17, ASSIGNMENTS = 18, IMAGE_CHUNK = 19, SETTINGS = 20, ERROR = 127;
    private static final double RANGE_SQUARED = 64.0 * 64.0;
    private final Map<String, CapeInfo> catalog = new LinkedHashMap<>();
    private final Map<UUID, String> assignments = new HashMap<>();
    private final Map<AssetKey, Identifier> textures = new HashMap<>();
    private final Map<AssetKey, ChunkAssembly> incoming = new HashMap<>();
    private final Set<AssetKey> requested = new HashSet<>();
    private Set<UUID> watched = Set.of();
    private String selected = "";
    private String uploadUrl = "";
    private boolean uploadOpenPending;
    private long tick;
    private boolean connected;
    private boolean catalogReceived;
    private String notice = "";

    public boolean isConnected() { return connected; }
    public boolean isCapeAssigned(UUID playerId) { return !assignments.getOrDefault(playerId, "").isEmpty(); }
    public String selected() { return selected; }
    public String uploadUrl() { return uploadUrl; }
    public String notice() { return notice; }
    public List<CapeInfo> capes() { return List.copyOf(catalog.values()); }
    public CapeInfo cape(String id) { return catalog.get(id); }

    public void connected() {
        connected = true;
        CapeClientNetwork.send(HELLO, out -> { });
    }

    public void tick(Minecraft client) {
        if (!connected || client.level == null || client.player == null || !CapeClientNetwork.canSend()) return;
        tick++;
        if (tick % 20 != 0) return;
        if (!catalogReceived) {
            CapeClientNetwork.send(HELLO, out -> { });
            return;
        }
        List<Player> nearbyPlayers = new ArrayList<>();
        for (Player other : client.level.players()) {
            if (other == client.player || other.distanceToSqr(client.player) > RANGE_SQUARED) continue;
            nearbyPlayers.add(other);
        }
        nearbyPlayers.sort(java.util.Comparator.comparingDouble(player -> player.distanceToSqr(client.player)));
        Set<UUID> nearby = new java.util.LinkedHashSet<>();
        for (Player player : nearbyPlayers) {
            if (nearby.size() == 80) break;
            nearby.add(player.getUUID());
        }
        watched = Set.copyOf(nearby);
        CapeClientNetwork.send(WATCH, out -> {
            out.writeByte(Math.min(80, watched.size()));
            int sent = 0;
            for (UUID id : watched) {
                if (sent++ >= 80) break;
                out.writeLong(id.getMostSignificantBits());
                out.writeLong(id.getLeastSignificantBits());
            }
        });
        requestSelectedAndNearby();
    }

    public void select(String capeId) {
        if (!capeId.isEmpty() && !catalog.containsKey(capeId)) return;
        selected = capeId;
        CapeClientNetwork.send(SELECT, out -> writeText(out, capeId));
        requestSelectedAndNearby();
    }

    private void requestSelectedAndNearby() {
        Set<String> ids = new HashSet<>(assignments.values());
        if (!selected.isEmpty()) ids.add(selected);
        for (String id : ids) {
            CapeInfo info = catalog.get(id);
            if (info == null) continue;
            request(new AssetKey(id, 0), info.capeHash());
            requestElytraIfWorn(id, info);
        }
    }

    private void requestElytraIfWorn(String capeId, CapeInfo info) {
        if (!info.hasElytra() || Minecraft.getInstance().level == null) return;
        for (Player player : Minecraft.getInstance().level.players()) {
            String assigned = player == Minecraft.getInstance().player ? selected : assignments.get(player.getUUID());
            if (capeId.equals(assigned) && player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(net.minecraft.world.item.Items.ELYTRA)) {
                request(new AssetKey(capeId, 1), info.elytraHash());
                return;
            }
        }
    }

    private void request(AssetKey key, String hash) {
        if (textures.containsKey(key) || !requested.add(key)) return;
        CapeClientNetwork.send(IMAGE_REQUEST, out -> {
            writeText(out, key.id);
            out.writeByte(key.kind);
        });
    }

    public Identifier capeTexture(UUID playerId) {
        String id = assignments.getOrDefault(playerId, "");
        if (playerId.equals(Minecraft.getInstance().player == null ? null : Minecraft.getInstance().player.getUUID()))
            id = selected;
        CapeInfo info = catalog.get(id);
        if (info == null) return null;
        AssetKey key = new AssetKey(id, 0);
        Identifier texture = textures.get(key);
        if (texture == null) request(key, info.capeHash());
        return texture;
    }

    /** Returns a catalog cape texture for GUI previews and requests it when needed. */
    public Identifier capeTexture(String capeId) {
        CapeInfo info = catalog.get(capeId);
        if (info == null) return null;
        AssetKey key = new AssetKey(capeId, 0);
        Identifier texture = textures.get(key);
        if (texture == null) request(key, info.capeHash());
        return texture;
    }

    public Identifier elytraTexture(UUID playerId) {
        String id = assignments.getOrDefault(playerId, "");
        if (playerId.equals(Minecraft.getInstance().player == null ? null : Minecraft.getInstance().player.getUUID())) id = selected;
        CapeInfo info = catalog.get(id);
        if (info == null || !info.hasElytra()) return null;
        AssetKey key = new AssetKey(id, 1);
        Identifier texture = textures.get(key);
        if (texture == null) request(key, info.elytraHash());
        return texture;
    }

    public boolean hasCapeFor(UUID playerId) {
        String id = assignments.getOrDefault(playerId, "");
        if (playerId.equals(Minecraft.getInstance().player == null ? null : Minecraft.getInstance().player.getUUID())) id = selected;
        return catalog.containsKey(id);
    }

    public void requestUploadLink() {
        uploadOpenPending = true;
        CapeClientNetwork.send(UPLOAD_LINK, out -> { });
    }

    public String takeUploadUrlRequest() {
        if (!uploadOpenPending || uploadUrl.isBlank()) return "";
        uploadOpenPending = false;
        return uploadUrl;
    }

    public void receive(byte[] packet) {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(packet))) {
            switch (in.readUnsignedByte()) {
                case CATALOG -> readCatalog(in);
                case ASSIGNMENTS -> readAssignments(in);
                case IMAGE_CHUNK -> readImageChunk(in);
                case SETTINGS -> uploadUrl = readText(in);
                case ERROR -> { notice = readText(in); uploadOpenPending = false; }
                default -> { }
            }
        } catch (Exception error) {
            notice = "收到无效的披风数据";
        }
    }

    private void readCatalog(DataInputStream in) throws IOException {
        String own = readText(in);
        int count = in.readUnsignedShort();
        if (count > 256) throw new IOException("catalog too large");
        Map<String, CapeInfo> next = new LinkedHashMap<>();
        for (int index = 0; index < count; index++) {
            CapeInfo info = new CapeInfo(readText(in), readText(in), readText(in), readText(in));
            next.put(info.id(), info);
        }
        catalog.clear();
        catalog.putAll(next);
        selected = own;
        catalogReceived = true;
        pruneAssets();
        requestSelectedAndNearby();
    }

    private void readAssignments(DataInputStream in) throws IOException {
        int count = in.readUnsignedByte();
        if (count > 80) throw new IOException("assignment list too large");
        Map<UUID, String> next = new HashMap<>();
        for (int index = 0; index < count; index++) {
            UUID id = new UUID(in.readLong(), in.readLong());
            String cape = readText(in);
            if (!cape.isEmpty() && catalog.containsKey(cape)) next.put(id, cape);
        }
        assignments.clear();
        assignments.putAll(next);
        pruneAssets();
        requestSelectedAndNearby();
    }

    private void pruneAssets() {
        Set<String> used = new HashSet<>(assignments.values());
        if (!selected.isEmpty()) used.add(selected);
        for (AssetKey key : List.copyOf(textures.keySet())) {
            if (used.contains(key.id) && catalog.containsKey(key.id)) continue;
            Identifier texture = textures.remove(key);
            if (texture != null) Minecraft.getInstance().getTextureManager().release(texture);
            requested.remove(key);
            incoming.remove(key);
        }
        requested.removeIf(key -> !used.contains(key.id) || !catalog.containsKey(key.id));
        incoming.keySet().removeIf(key -> !used.contains(key.id) || !catalog.containsKey(key.id));
    }

    private void readImageChunk(DataInputStream in) throws Exception {
        String id = readText(in);
        int kind = in.readUnsignedByte();
        String hash = readText(in);
        int part = in.readUnsignedShort();
        int total = in.readUnsignedShort();
        int length = in.readUnsignedShort();
        CapeInfo info = catalog.get(id);
        String expectedHash = info == null ? "" : kind == 0 ? info.capeHash() : kind == 1 ? info.elytraHash() : "";
        if (expectedHash.isEmpty() || !expectedHash.equals(hash) || !hash.matches("[0-9a-f]{64}")
                || total < 1 || total > 64 || part >= total || length > 24 * 1024 || length > in.available())
            throw new IOException("bad image chunk bounds");
        byte[] payload = in.readNBytes(length);
        AssetKey key = new AssetKey(id, kind);
        if (!incoming.containsKey(key) && incoming.size() >= 256) throw new IOException("too many active downloads");
        ChunkAssembly assembly = incoming.computeIfAbsent(key, ignored -> new ChunkAssembly(hash, total));
        if (!assembly.hash.equals(hash) || assembly.parts.length != total) { incoming.remove(key); requested.remove(key); return; }
        if (assembly.parts[part] != null) return;
        assembly.parts[part] = payload;
        assembly.received++;
        if (assembly.received != total) return;
        int size = Arrays.stream(assembly.parts).mapToInt(bytes -> bytes == null ? 0 : bytes.length).sum();
        if (size < 1 || size > 1_048_576) { incoming.remove(key); requested.remove(key); return; }
        byte[] imageBytes = new byte[size];
        int offset = 0;
        for (byte[] bytes : assembly.parts) {
            if (bytes == null) { incoming.remove(key); requested.remove(key); return; }
            System.arraycopy(bytes, 0, imageBytes, offset, bytes.length);
            offset += bytes.length;
        }
        incoming.remove(key);
        String actualHash = java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(imageBytes));
        if (!actualHash.equals(hash)) { requested.remove(key); notice = "披风文件校验失败"; return; }
        NativeImage pixels = NativeImage.read(new ByteArrayInputStream(imageBytes));
        if (pixels.getWidth() != 64 || pixels.getHeight() != 32) { pixels.close(); requested.remove(key); return; }
        Identifier textureId = Identifier.fromNamespaceAndPath("cloudcape", "runtime/" + id + (kind == 0 ? "_cape" : "_elytra"));
        Minecraft.getInstance().getTextureManager().register(textureId,
                new DynamicTexture(() -> "CloudCAPE " + id, pixels));
        textures.put(key, textureId);
        requested.remove(key);
        notice = "已下载：" + catalog.getOrDefault(id, new CapeInfo(id, id, "", "")).name();
    }

    public void clearSession() {
        if (!connected && textures.isEmpty() && assignments.isEmpty()) return;
        connected = false;
        catalogReceived = false;
        Minecraft client = Minecraft.getInstance();
        textures.values().forEach(client.getTextureManager()::release);
        textures.clear();
        incoming.clear();
        requested.clear();
        assignments.clear();
        catalog.clear();
        watched = Set.of();
        selected = "";
        uploadUrl = "";
        uploadOpenPending = false;
        tick = 0;
    }

    private static void writeText(DataOutputStream out, String value) throws IOException {
        byte[] data = value.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        if (data.length > 4096) throw new IOException("text too long");
        out.writeShort(data.length);
        out.write(data);
    }

    private static String readText(DataInputStream in) throws IOException {
        int length = in.readUnsignedShort();
        if (length > 4096 || length > in.available()) throw new IOException("invalid text length");
        return new String(in.readNBytes(length), java.nio.charset.StandardCharsets.UTF_8);
    }

    private record AssetKey(String id, int kind) { }
    private static final class ChunkAssembly {
        private final String hash;
        private final byte[][] parts;
        private int received;
        private ChunkAssembly(String hash, int total) { this.hash = hash; parts = new byte[total][]; }
    }
}
