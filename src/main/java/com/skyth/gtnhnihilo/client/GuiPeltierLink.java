package com.skyth.gtnhnihilo.client;

import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.StatCollector;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import com.skyth.gtnhnihilo.Net;
import com.skyth.gtnhnihilo.peltier.PeltierLink;
import com.skyth.gtnhnihilo.peltier.PeltierNet;

/**
 * The Peltier link screen, laid out like an old Tesseract's: a name box with Add, the owner's links below (each with
 * where its other end is), and Join, Leave and Remove. Two controllers that join the same link are a pair. Players who
 * may not change the link see the same screen with nothing to press.
 */
public class GuiPeltierLink extends GuiScreen {

    private static final int W = 220, H = 194, ROW = 12, ROWS = 9;
    private static final int ADD = 0, REMOVE = 1, JOIN = 2, LEAVE = 3, UP = 4, DOWN = 5;

    private PeltierNet.Screen data;
    private GuiTextField name;
    private int selected = -1, scroll;
    private long lastClick;
    private int left, top;

    public GuiPeltierLink(PeltierNet.Screen data) {
        this.data = data;
    }

    public boolean isFor(PeltierNet.Screen m) {
        return m.x == data.x && m.y == data.y && m.z == data.z;
    }

    public void refresh(PeltierNet.Screen m) {
        String was = selected >= 0 && selected < data.list.size() ? data.list.get(selected)[0] : null;
        data = m;
        selected = -1;
        for (int i = 0; i < m.list.size(); i++) if (m.list.get(i)[0].equals(was)) selected = i;
        scroll = Math.max(0, Math.min(scroll, m.list.size() - ROWS));
        updateButtons();
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        left = (width - W) / 2;
        top = (height - H) / 2;
        String typed = name == null ? "" : name.getText(); // the window was resized
        name = new GuiTextField(fontRendererObj, left + 8, top + 34, W - 64, 14);
        name.setMaxStringLength(PeltierNet.MAX_NAME);
        name.setText(typed);
        name.setFocused(data.mayChange);
        buttonList.clear();
        buttonList.add(new GuiButton(ADD, left + W - 52, top + 31, 20, 20, "+"));
        buttonList.add(new GuiButton(REMOVE, left + W - 28, top + 31, 20, 20, "-"));
        buttonList.add(new GuiButton(UP, left + W - 28, top + 56, 20, 20, "\u25b2"));
        buttonList.add(new GuiButton(DOWN, left + W - 28, top + 56 + ROW * ROWS - 18, 20, 20, "\u25bc"));
        buttonList.add(new GuiButton(JOIN, left + 8, top + H - 26, 96, 20, tr("join")));
        buttonList.add(new GuiButton(LEAVE, left + W - 104, top + H - 26, 96, 20, tr("leave")));
        updateButtons();
    }

    private static String tr(String k) {
        return StatCollector.translateToLocal("gtnhnihilo.peltier.gui." + k);
    }

    private boolean canAdd() {
        return !name.getText()
            .trim()
            .isEmpty();
    }

    /** Row {@code i} is a link this machine is not on. */
    private boolean canJoin(int i) {
        return data.mayChange && i >= 0 && i < data.list.size() && !data.list.get(i)[0].equals(data.current);
    }

    private void updateButtons() {
        for (Object o : buttonList) {
            GuiButton b = (GuiButton) o;
            switch (b.id) {
                case ADD -> b.enabled = data.mayChange && canAdd();
                case REMOVE -> b.enabled = canJoin(selected) && data.list.get(selected)[1].isEmpty();
                case JOIN -> b.enabled = canJoin(selected);
                case LEAVE -> b.enabled = data.mayChange && !data.current.isEmpty();
                case UP -> b.enabled = scroll > 0;
                case DOWN -> b.enabled = scroll + ROWS < data.list.size();
                default -> {}
            }
        }
    }

    private void send(int op, String n) {
        Net.CHANNEL.sendToServer(new PeltierNet.Action(data.x, data.y, data.z, op, n));
    }

    @Override
    protected void actionPerformed(GuiButton b) {
        switch (b.id) {
            case ADD -> {
                send(PeltierNet.Action.CREATE, name.getText());
                name.setText("");
            }
            case REMOVE -> send(PeltierNet.Action.DELETE, data.list.get(selected)[0]);
            case JOIN -> send(PeltierNet.Action.SELECT, data.list.get(selected)[0]);
            case LEAVE -> send(PeltierNet.Action.CLEAR, "");
            case UP -> scroll = Math.max(0, scroll - 1);
            case DOWN -> scroll = Math.min(Math.max(0, data.list.size() - ROWS), scroll + 1);
            default -> {}
        }
        updateButtons();
    }

    @Override
    protected void keyTyped(char c, int key) {
        if (key == Keyboard.KEY_RETURN && data.mayChange && canAdd()) {
            actionPerformed((GuiButton) buttonList.get(ADD));
            return;
        }
        if (name.textboxKeyTyped(c, key)) {
            updateButtons();
            return;
        }
        super.keyTyped(c, key);
    }

    @Override
    protected void mouseClicked(int x, int y, int button) {
        super.mouseClicked(x, y, button);
        if (data.mayChange) name.mouseClicked(x, y, button);
        int lx = left + 8, ly = top + 56;
        if (x >= lx && x < left + W - 32 && y >= ly && y < ly + ROW * ROWS) {
            int i = scroll + (y - ly) / ROW;
            if (i < data.list.size()) {
                long now = Minecraft.getSystemTime();
                // a second click on the same row soon after joins it
                if (button == 0 && i == selected && now - lastClick < 400 && canJoin(i))
                    send(PeltierNet.Action.SELECT, data.list.get(i)[0]);
                selected = i;
                lastClick = now;
            }
            updateButtons();
        }
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int d = Mouse.getEventDWheel();
        if (d != 0) {
            scroll = Math.max(0, Math.min(Math.max(0, data.list.size() - ROWS), scroll - Integer.signum(d)));
            updateButtons();
        }
    }

    @Override
    public void updateScreen() {
        name.updateCursorCounter();
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void drawScreen(int mx, int my, float t) {
        drawDefaultBackground();
        drawRect(left, top, left + W, top + H, 0xFFC6C6C6);
        drawRect(left + 1, top + 1, left + W - 1, top + H - 1, 0xFF8B8B8B);
        drawRect(left + 2, top + 2, left + W - 2, top + H - 2, 0xFFC6C6C6);
        String title = tr(data.kind == 0 ? "title_generator" : "title_array");
        fontRendererObj.drawString(title, left + (W - fontRendererObj.getStringWidth(title)) / 2, top + 6, 0x404040);
        fontRendererObj.drawString(fontRendererObj.trimStringToWidth(status(), W - 16), left + 8, top + 19, 0x404040);
        if (data.mayChange) {
            name.drawTextBox();
            if (name.getText()
                .isEmpty() && !name.isFocused())
                fontRendererObj.drawString(tr("name_hint"), left + 12, top + 37, 0x808080);
        } else {
            String locked = StatCollector.translateToLocalFormatted("gtnhnihilo.peltier.gui.locked", data.owner);
            fontRendererObj.drawString(fontRendererObj.trimStringToWidth(locked, W - 64), left + 8, top + 37, 0x404040);
        }
        int lx = left + 8, ly = top + 56, lw = W - 40;
        drawRect(lx - 1, ly - 1, lx + lw + 1, ly + ROW * ROWS + 1, 0xFF373737);
        drawRect(lx, ly, lx + lw, ly + ROW * ROWS, 0xFF1E1E1E);
        if (data.list.isEmpty()) fontRendererObj.drawString(tr("empty"), lx + 4, ly + 3, 0x808080);
        for (int r = 0; r < ROWS && scroll + r < data.list.size(); r++) {
            int i = scroll + r;
            String[] f = data.list.get(i);
            int y = ly + r * ROW;
            if (i == selected) drawRect(lx, y, lx + lw, y + ROW, 0xFF4A6A8A);
            boolean mine = f[0].equals(data.current);
            String label = (mine ? "\u25b6 " : "") + f[0];
            String where = fontRendererObj.trimStringToWidth(f[1].isEmpty() ? tr("nobody") : f[1], lw / 2);
            int ww = fontRendererObj.getStringWidth(where);
            label = fontRendererObj.trimStringToWidth(label, lw - ww - 12);
            fontRendererObj.drawString(label, lx + 3, y + 2, mine ? 0xFFFF55 : 0xE0E0E0);
            fontRendererObj.drawString(where, lx + lw - ww - 3, y + 2, 0x909090);
        }
        super.drawScreen(mx, my, t);
    }

    private String status() {
        if (data.current.isEmpty()) return tr("status_none");
        String state = StatCollector.translateToLocal(
            "gtnhnihilo.peltier.short." + PeltierLink.State.values()[data.state].name()
                .toLowerCase(Locale.ROOT));
        String line = StatCollector.translateToLocalFormatted("gtnhnihilo.peltier.gui.status_on", data.current) + " - "
            + state;
        // the list marks the link too, so with a long name the state alone will do
        return fontRendererObj.getStringWidth(line) <= W - 16 ? line
            : Character.toUpperCase(state.charAt(0)) + state.substring(1);
    }
}
