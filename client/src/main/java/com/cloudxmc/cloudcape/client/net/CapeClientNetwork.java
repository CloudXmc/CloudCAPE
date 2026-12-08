package com.cloudxmc.cloudcape.client.net;

import com.cloudxmc.cloudcape.client.CloudCAPEClient;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;

public final class CapeClientNetwork {
    private CapeClientNetwork() { }

    public static void register() {
        PayloadTypeRegistry.playC2S().register(CapePayload.TYPE, CapePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(CapePayload.TYPE, CapePayload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(CapePayload.TYPE,
                (payload, context) -> context.client().execute(() -> CloudCAPEClient.RUNTIME.receive(payload.bytes())));
    }

    public static boolean canSend() { return ClientPlayNetworking.canSend(CapePayload.TYPE); }

    public static void send(byte[] payload) {
        if (canSend()) ClientPlayNetworking.send(new CapePayload(payload));
    }

    public static void send(int op, Writer writer) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeByte(op);
            writer.write(out);
            send(bytes.toByteArray());
        } catch (IOException ignored) { }
    }

    @FunctionalInterface public interface Writer { void write(DataOutputStream out) throws IOException; }
}
