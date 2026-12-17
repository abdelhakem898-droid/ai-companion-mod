package com.djelloul.aicompanion.client.gui;

import com.djelloul.aicompanion.AICompanionMod;
import com.djelloul.aicompanion.entity.AICompanionEntity;
import com.djelloul.aicompanion.network.PacketHandler;
import com.djelloul.aicompanion.network.packet.CompanionCommandPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class CompanionCommandScreen extends Screen {
    private static final ResourceLocation BG_TEXTURE = new ResourceLocation(AICompanionMod.MOD_ID, "textures/gui/command_gui.png");

    private final AICompanionEntity companion;
    private EditBox nameEditBox;
    private int guiLeft;
    private int guiTop;
    private static final int GUI_WIDTH = 256;
    private static final int GUI_HEIGHT = 220;

    public CompanionCommandScreen(AICompanionEntity companion) {
        super(Component.translatable("screen.aicompanion.command_gui.title"));
        this.companion = companion;
    }

    @Override
    protected void init() {
        this.guiLeft = (this.width - GUI_WIDTH) / 2;
        this.guiTop = (this.height - GUI_HEIGHT) / 2;

        // Name edit box
        this.nameEditBox = new EditBox(this.font, this.guiLeft + 20, this.guiTop + 30, 160, 20, Component.translatable("screen.aicompanion.command_gui.rename"));
        this.nameEditBox.setValue(companion.getCustomName() != null ? companion.getCustomName().getString() : "");
        this.nameEditBox.setMaxLength(32);
        this.addRenderableWidget(this.nameEditBox);

        // Command buttons
        int buttonWidth = 100;
        int buttonHeight = 20;
        int startX = this.guiLeft + 10;
        int startY = this.guiLeft + 60;

        AICompanionEntity.Command[] commands = AICompanionEntity.Command.values();
        for (int i = 0; i < commands.length; i++) {
            AICompanionEntity.Command command = commands[i];
            int x = startX + (i % 2) * (buttonWidth + 10);
            int y = startY + (i / 2) * (buttonHeight + 5);

            String translationKey = getCommandTranslationKey(command);
            Button button = Button.builder(Component.translatable(translationKey), btn -> {
                sendCommand(command);
                this.onClose();
            }).bounds(x, y, buttonWidth, buttonHeight).build();

            this.addRenderableWidget(button);
        }

        // Rename button
        Button renameButton = Button.builder(Component.translatable("screen.aicompanion.command_gui.rename"), btn -> {
            String newName = this.nameEditBox.getValue().trim();
            if (!newName.isEmpty()) {
                PacketHandler.sendToServer(new CompanionCommandPacket(companion.getId(), newName));
                this.onClose();
            }
        }).bounds(this.guiLeft + 190, this.guiTop + 30, 50, 20).build();
        this.addRenderableWidget(renameButton);

        // Inventory button
        Button inventoryButton = Button.builder(Component.translatable("screen.aicompanion.command_gui.inventory"), btn -> {
            // Open inventory - send packet to server to open the menu
            if (this.minecraft.player instanceof net.minecraft.client.player.LocalPlayer localPlayer) {
                PacketHandler.sendToServer(new CompanionCommandPacket(companion.getId(), "open_inventory"));
            }
            this.onClose();
        }).bounds(this.guiLeft + 10, this.guiTop + GUI_HEIGHT - 30, 100, 20).build();
        this.addRenderableWidget(inventoryButton);

        // Close button
        Button closeButton = Button.builder(Component.translatable("gui.done"), btn -> this.onClose())
                .bounds(this.guiLeft + GUI_WIDTH - 110, this.guiTop + GUI_HEIGHT - 30, 100, 20).build();
        this.addRenderableWidget(closeButton);
    }

    private String getCommandTranslationKey(AICompanionEntity.Command command) {
        return switch (command) {
            case FOLLOW -> "screen.aicompanion.command_gui.follow";
            case STAY -> "screen.aicompanion.command_gui.stay";
            case ATTACK_TARGET -> "screen.aicompanion.command_gui.attack";
            case FARM -> "screen.aicompanion.command_gui.farm";
            case MINE -> "screen.aicompanion.command_gui.mine";
            case BUILD -> "screen.aicompanion.command_gui.build";
            case DEPOSIT -> "screen.aicompanion.command_gui.deposit";
            case PATROL -> "screen.aicompanion.command_gui.patrol";
            case GUARD -> "screen.aicompanion.command_gui.guard";
        };
    }

    private void sendCommand(AICompanionEntity.Command command) {
        PacketHandler.sendToServer(new CompanionCommandPacket(companion.getId(), command));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);

        // Draw background
        graphics.blit(BG_TEXTURE, this.guiLeft, this.guiTop, 0, 0, GUI_WIDTH, GUI_HEIGHT);

        // Draw title
        graphics.drawString(this.font, this.title, this.guiLeft + 10, this.guiTop + 8, 0xFFFFFF);

        // Draw health
        String healthText = Component.translatable("screen.aicompanion.command_gui.health",
                (int) companion.getHealth(), (int) companion.getMaxHealth()).getString();
        graphics.drawString(this.font, healthText, this.guiLeft + 10, this.guiTop + GUI_HEIGHT - 55, 0xFF5555);

        // Draw current command
        String commandText = Component.translatable("screen.aicompanion.command_gui.command",
                Component.translatable(getCommandTranslationKey(companion.getCurrentCommand())).getString()).getString();
        graphics.drawString(this.font, commandText, this.guiLeft + 10, this.guiTop + GUI_HEIGHT - 40, 0xAAAAAA);

        // Draw Epic Fight / Punchy status
        String epicText = Component.translatable("screen.aicompanion.command_gui.epic_fight",
                companion.isEpicFightActive() ? "Active" : "Inactive").getString();
        graphics.drawString(this.font, epicText, this.guiLeft + 10, this.guiTop + GUI_HEIGHT - 25,
                companion.isEpicFightActive() ? 0x00FF00 : 0xFF0000);

        String punchyText = Component.translatable("screen.aicompanion.command_gui.punchy",
                companion.isPunchyActive() ? "Active" : "Inactive").getString();
        graphics.drawString(this.font, punchyText, this.guiLeft + 10, this.guiTop + GUI_HEIGHT - 10,
                companion.isPunchyActive() ? 0x00FF00 : 0xFF0000);

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(null);
    }
}