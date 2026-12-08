package com.cloudxmc.cloudcape.client;

import com.cloudxmc.cloudcape.client.net.CapeInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;

import java.net.URI;
import java.util.List;

/** 按照浏览器设计稿呈现的 CloudCAPE 玻璃风格衣橱。 */
public final class CapeWardrobeScreen extends Screen {
    private static final int DESIGN_WIDTH = 1040;
    private static final int DESIGN_HEIGHT = 650;
    private static final int LEFT_WIDTH = 710;
    private static final int PINK = 0xFFF2A9C2;
    private static final int TEXT = 0xFFF7F1F4;
    private static final int MUTED = 0xFFB9AEB5;
    private static final int LINE = 0x24FFFFFF;

    private final Screen parent;
    private String draftSelection = "";
    private float scale = 1.0F;
    private int originX, originY, scrollRow;
    private int lastMouseX, lastMouseY;

    public CapeWardrobeScreen(Screen parent) {
        super(Component.translatable("screen.cloudcape.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        draftSelection = CloudCAPEClient.RUNTIME.selected();
        // 画布严格沿用网页稿 1040×650 比例，窗口留出 12px 呼吸边距。
        scale = Math.min((width - 24.0F) / DESIGN_WIDTH, (height - 24.0F) / DESIGN_HEIGHT);
        originX = Math.round((width - DESIGN_WIDTH * scale) / 2.0F);
        originY = Math.round((height - DESIGN_HEIGHT * scale) / 2.0F);
    }

    @Override
    public void tick() {
        super.tick();
        String url = CloudCAPEClient.RUNTIME.takeUploadUrlRequest();
        if (!url.isBlank()) {
            try {
                URI uri = URI.create(url);
                if ("https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null) Util.getPlatform().openUri(uri);
            } catch (RuntimeException ignored) { }
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        lastMouseX = designX(mouseX);
        lastMouseY = designY(mouseY);
        // 不调用 Screen.renderBackground：Minecraft 1.21.11 每帧只能模糊一次。
        graphics.fill(0, 0, width, height, 0xB0101018);
        graphics.pose().pushMatrix();
        graphics.pose().translate(originX, originY);
        graphics.pose().scale(scale, scale);
        drawBackdrop(graphics);
        drawHeader(graphics);
        drawWardrobe(graphics);
        drawPreview(graphics);
        graphics.pose().popMatrix();
    }

    private void drawBackdrop(GuiGraphics g) {
        g.fill(0, 0, DESIGN_WIDTH, DESIGN_HEIGHT, 0xE6221F28);
        g.fill(0, 0, DESIGN_WIDTH, 650, 0x60221F28);
        g.fill(0, 0, DESIGN_WIDTH, 1, 0x50FFFFFF);
        g.fill(0, 0, 1, DESIGN_HEIGHT, 0x30FFFFFF);
        g.fill(1, 1, DESIGN_WIDTH - 1, 67, 0x0AFFFFFF);
        g.fill(0, 67, DESIGN_WIDTH, 68, LINE);
        g.fill(LEFT_WIDTH, 68, LEFT_WIDTH + 1, DESIGN_HEIGHT, LINE);
        // 柔和的粉色高光，模拟网页玻璃面板的环境反射。
        g.fill(0, 68, 2, DESIGN_HEIGHT, 0x08F2A9C2);
        g.fill(LEFT_WIDTH + 1, 68, DESIGN_WIDTH, DESIGN_HEIGHT, 0x081D1820);
    }

    private void drawHeader(GuiGraphics g) {
        drawPanel(g, 28, 19, 30, 30, 0x35E998B3);
        g.drawCenteredString(font, "✦", 43, 27, 0xFFFFD8E5);
        g.drawString(font, "CloudCAPE", 70, 30, TEXT, false);
        String server = Component.translatable("screen.cloudcape.footer.server").getString();
        int serverX = DESIGN_WIDTH - 28 - font.width(server);
        g.fill(serverX - 16, 30, serverX - 9, 37, 0xFF9EE2BE);
        g.drawString(font, server, serverX, 30, 0xFFC9C0C5, false);
    }

    private void drawWardrobe(GuiGraphics g) {
        int x = 34;
        g.drawString(font, "W A R D R O B E  /  C A P E S", x, 101, 0xFFEEB2C7, false);
        g.drawString(font, Component.translatable("screen.cloudcape.title"), x, 126, TEXT, false);
        g.drawString(font, Component.translatable("screen.cloudcape.subtitle"), x, 149, MUTED, false);

        drawTab(g, "全部", x, 177, true);
        drawTab(g, "已拥有", x + 57, 177, false);
        String count = CloudCAPEClient.RUNTIME.capes().size() + " 款可用";
        g.drawString(font, count, 648 - font.width(count), 185, 0xFFAAA0A8, false);
        g.fill(x, 208, 648, 209, LINE);

        List<CapeInfo> capes = CloudCAPEClient.RUNTIME.capes();
        int cardTop = 227;
        int cardWidth = 190;
        int cardHeight = 172;
        int gap = 12;
        int maxRows = 2;
        int rows = Math.max(1, Math.min(maxRows, (DESIGN_HEIGHT - cardTop - 67 + gap) / (cardHeight + gap)));
        int totalRows = (capes.size() + 1 + 2) / 3;
        scrollRow = Math.min(scrollRow, Math.max(0, totalRows - rows));
        int first = scrollRow * 3;
        g.enableScissor(34, cardTop, 648, DESIGN_HEIGHT - 55);
        for (int slot = 0; slot < rows * 3; slot++) {
            int item = first + slot;
            if (item > capes.size()) break;
            int cx = x + (slot % 3) * (cardWidth + gap);
            int cy = cardTop + (slot / 3) * (cardHeight + gap);
            if (item == 0) drawNoneCard(g, cx, cy, cardWidth, cardHeight, draftSelection.isEmpty(), lastMouseX, lastMouseY);
            else drawCapeCard(g, cx, cy, cardWidth, cardHeight, capes.get(item - 1), capes.get(item - 1).id().equals(draftSelection), lastMouseX, lastMouseY);
        }
        g.disableScissor();
        g.drawString(font, "◈", 34, 619, 0xFFD8CBD3, false);
        g.drawString(font, trimToWidth("披风文件由服务器管理，加入后自动同步到客户端缓存", 455), 52, 619, 0xFF8F8790, false);
        boolean uploadHover = inside(552, 606, 96, 29, lastMouseX, lastMouseY);
        drawPanel(g, 552, 606, 96, 29, uploadHover ? 0x24FFFFFF : 0x12FFFFFF);
        g.drawCenteredString(font, Component.translatable("screen.cloudcape.action.upload"), 600, 616, 0xFFE2D7DE);
        if (!CloudCAPEClient.RUNTIME.notice().isBlank()) {
            g.drawString(font, trimToWidth(CloudCAPEClient.RUNTIME.notice(), 560), 34, 635, 0xFFFFC5D8, false);
        }
    }

    private void drawCapeCard(GuiGraphics g, int x, int y, int w, int h, CapeInfo cape, boolean selected, int mx, int my) {
        boolean hover = inside(x, y, w, h, mx, my);
        int fill = selected ? 0x36D783A3 : hover ? 0x18FFFFFF : 0x14FFFFFF;
        drawPanel(g, x, y, w, h, fill);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0x08FFFFFF);
        if (selected) g.fill(x + 1, y + 1, x + w - 1, y + 2, 0xFFF1B5CC);
        drawPanel(g, x + 12, y + 12, w - 24, 104, 0x3807080B);
        Identifier texture = CloudCAPEClient.RUNTIME.capeTexture(cape.id());
        if (texture != null) {
            // 64×32 披风纹理保持 2:1 比例，避免网页稿以外的横向拉伸。
            g.blit(texture, x + w / 2 - 56, y + 36, 112, 56, 0F, 0F, 1F, 1F);
        } else {
            g.drawCenteredString(font, "✦", x + w / 2, y + 56, PINK);
        }
        g.drawString(font, trimToWidth(cape.name(), w - 44), x + 12, y + 127, TEXT, false);
        g.drawString(font, cape.hasElytra() ? "猫猫系列 · 披风 + 鞘翅" : "服务器精选", x + 12, y + 145, 0xFFA99FA6, false);
        drawCheck(g, x + w - 27, y + 12, selected);
    }

    private void drawNoneCard(GuiGraphics g, int x, int y, int w, int h, boolean selected, int mx, int my) {
        boolean hover = inside(x, y, w, h, mx, my);
        drawPanel(g, x, y, w, h, selected ? 0x24D783A3 : hover ? 0x14FFFFFF : 0x081FFFFFF);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, selected ? 0xFFF1B5CC : 0x38FFFFFF);
        g.drawCenteredString(font, "−", x + w / 2, y + 64, 0xFFF4B9CD);
        g.drawCenteredString(font, Component.translatable("screen.cloudcape.cape.none"), x + w / 2, y + 91, 0xFFC8BAC3);
        g.drawCenteredString(font, "不显示披风", x + w / 2, y + 111, 0xFF8F8790);
    }

    private void drawCheck(GuiGraphics g, int x, int y, boolean selected) {
        g.fill(x, y, x + 17, y + 17, selected ? 0xFFF0AEC7 : 0x6617151C);
        g.fill(x, y, x + 17, y + 1, 0x66FFFFFF);
        g.drawCenteredString(font, selected ? "✓" : "", x + 8, y + 4, 0xFF30212A);
    }

    private void drawTab(GuiGraphics g, String label, int x, int y, boolean active) {
        int w = label.equals("已拥有") ? 57 : 45;
        if (active) drawPanel(g, x, y, w, 28, 0x26F1AAC3);
        g.drawCenteredString(font, label, x + w / 2, y + 9, active ? 0xFFFFE1EB : 0xFFB8AFB7);
    }

    private void drawPreview(GuiGraphics g) {
        int x = 710;
        g.drawString(font, "预览", x + 22, 94, 0xFFDCD1D8, false);
        String sub = "正面 · 角色展示";
        g.drawString(font, sub, 1018 - font.width(sub), 94, 0xFFA49AA2, false);
        int sx = x + 22, sy = 118, sw = 286, sh = 365;
        drawPanel(g, sx, sy, sw, sh, 0x17090A0E);
        g.fill(sx + 1, sy + 1, sx + sw - 1, sy + 2, 0x16FFFFFF);
        g.fill(sx + 1, sy + 90, sx + sw - 1, sy + 250, 0x06EAA9C5);
        drawAvatar(g, sx + sw / 2, sy + 184);
        g.drawCenteredString(font, "角色预览 · 仅本地显示", sx + sw / 2, sy + sh - 20, 0xFF8F8790);

        drawPanel(g, sx, 495, sw, 48, 0x12FFFFFF);
        Identifier texture = draftSelection.isEmpty() ? null : CloudCAPEClient.RUNTIME.capeTexture(draftSelection);
        if (texture != null) g.blit(texture, sx + 8, 501, 31, 16, 0F, 0F, 1F, 1F);
        else g.drawCenteredString(font, "−", sx + 24, 512, PINK);
        String name = selectedCapeName();
        g.drawString(font, trimToWidth(name, 218), sx + 49, 505, TEXT, false);
        g.drawString(font, "已下载 · 点击应用以穿戴", sx + 49, 522, 0xFFA79CA5, false);

        boolean hover = inside(732, 558, 286, 39, lastMouseX, lastMouseY);
        drawPanel(g, 732, 558, 286, 39, hover ? 0xFFF4BCD0 : 0xFFE9ADC4);
        g.drawCenteredString(font, Component.translatable("screen.cloudcape.action.apply"), 875, 573, 0xFF362631);
        g.drawCenteredString(font, "打开衣橱   Alt  +  Y", 875, 610, 0xFF887F88);
        g.fill(866, 608, 884, 625, 0x0BFFFFFF);
    }

    /** 简洁的正面像素风角色剪影，按网页稿的头身比例和披风层级绘制。 */
    private void drawAvatar(GuiGraphics g, int cx, int cy) {
        // 披风先绘制在身体后侧。
        Identifier texture = draftSelection.isEmpty() ? null : CloudCAPEClient.RUNTIME.capeTexture(draftSelection);
        if (texture != null) g.blit(texture, cx - 37, cy - 56, 74, 139, 0F, 0F, 1F, 1F);
        else if (!draftSelection.isEmpty()) g.fill(cx - 37, cy - 56, cx + 37, cy + 83, 0xCCB94F72);
        // 手臂与腿。
        g.fill(cx - 66, cy - 27, cx - 37, cy + 65, 0xFF493A47);
        g.fill(cx + 37, cy - 27, cx + 66, cy + 65, 0xFF493A47);
        g.fill(cx - 31, cy + 102, cx - 3, cy + 184, 0xFF39313A);
        g.fill(cx + 3, cy + 102, cx + 31, cy + 184, 0xFF60545F);
        // 躯干和头部。
        g.fill(cx - 36, cy - 46, cx + 36, cy + 59, 0xFF685966);
        g.fill(cx - 30, cy - 112, cx + 30, cy - 51, 0xFFD2B4A6);
        g.fill(cx - 30, cy - 112, cx + 30, cy - 103, 0xFF493B44);
        g.fill(cx - 24, cy - 103, cx + 24, cy - 98, 0xFF493B44);
        g.fill(cx - 16, cy - 78, cx - 9, cy - 73, 0xFF41323B);
        g.fill(cx + 9, cy - 78, cx + 16, cy - 73, 0xFF41323B);
        // 轻微高光边缘，保留玻璃稿的柔和质感。
        g.fill(cx - 35, cy - 44, cx - 33, cy + 55, 0x18FFFFFF);
    }

    private void drawPanel(GuiGraphics g, int x, int y, int w, int h, int fill) {
        g.fill(x, y, x + w, y + h, fill);
        g.fill(x, y, x + w, y + 1, 0x26FFFFFF);
        g.fill(x, y, x + 1, y + h, 0x18FFFFFF);
    }

    private String selectedCapeName() {
        return CloudCAPEClient.RUNTIME.capes().stream().filter(cape -> cape.id().equals(draftSelection)).map(CapeInfo::name)
                .findFirst().orElse(Component.translatable("screen.cloudcape.cape.none").getString());
    }

    private String trimToWidth(String value, int maxWidth) {
        if (font.width(value) <= maxWidth) return value;
        String suffix = "…";
        while (value.length() > 1 && font.width(value + suffix) > maxWidth) value = value.substring(0, value.length() - 1);
        return value + suffix;
    }

    private int designX(double screenX) { return Math.round(((float) screenX - originX) / scale); }
    private int designY(double screenY) { return Math.round(((float) screenY - originY) / scale); }
    private boolean inside(int x, int y, int w, int h, double mx, double my) { return mx >= x && mx <= x + w && my >= y && my <= y + h; }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) return super.mouseClicked(event, doubleClick);
        int mx = designX(event.x()), my = designY(event.y());
        if (inside(732, 558, 286, 39, mx, my)) {
            playUiClick();
            CloudCAPEClient.RUNTIME.select(draftSelection);
            return true;
        }
        if (inside(552, 606, 96, 29, mx, my)) {
            playUiClick();
            CloudCAPEClient.RUNTIME.requestUploadLink();
            return true;
        }
        List<CapeInfo> capes = CloudCAPEClient.RUNTIME.capes();
        int first = scrollRow * 3;
        for (int slot = 0; slot < 6; slot++) {
            int item = first + slot;
            if (item > capes.size()) break;
            int cx = 34 + (slot % 3) * 202;
            int cy = 227 + (slot / 3) * 184;
            if (inside(cx, cy, 190, 172, mx, my)) {
                draftSelection = item == 0 ? "" : capes.get(item - 1).id();
                playUiClick();
                return true;
            }
        }
        // 面板以外区域点击关闭，延续轻量衣橱交互。
        if (mx < 0 || my < 0 || mx > DESIGN_WIDTH || my > DESIGN_HEIGHT) { onClose(); return true; }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double deltaX, double deltaY) {
        int totalRows = (CloudCAPEClient.RUNTIME.capes().size() + 1 + 2) / 3;
        int maxRow = Math.max(0, totalRows - 2);
        if (deltaY < 0) scrollRow = Math.min(maxRow, scrollRow + 1);
        else if (deltaY > 0) scrollRow = Math.max(0, scrollRow - 1);
        return true;
    }

    private void playUiClick() { Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F)); }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { Minecraft.getInstance().setScreen(parent); }
}
