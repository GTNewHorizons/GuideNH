package com.hfstudio.guidenh.client.command;

import java.util.function.Consumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiYesNo;
import net.minecraft.client.gui.GuiYesNoCallback;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.command.ICommandSender;
import net.minecraft.util.ChatComponentTranslation;

import com.hfstudio.guidenh.client.GuideNhClientTaskScheduler;
import com.hfstudio.guidenh.guide.internal.GuidebookText;

public class GuideExportConfirmation implements GuiYesNoCallback {

    private final ICommandSender sender;
    private final NetHandlerPlayClient connection;
    private final GuiYesNo dialog;
    private final Runnable export;

    private GuideExportConfirmation(ICommandSender sender, NetHandlerPlayClient connection, String command,
        Runnable export) {
        this.sender = sender;
        this.connection = connection;
        this.export = export;
        this.dialog = new GuiYesNo(this, GuidebookText.CommandExportConfirm.text(), command, 0);
    }

    public static void request(ICommandSender sender, String command, String[] args, Consumer<String[]> action) {
        Minecraft client = Minecraft.getMinecraft();
        NetHandlerPlayClient connection = client.getNetHandler();
        if (sender == null || connection == null || sender != client.thePlayer) return;

        String[] snapshot = args.clone();
        // GuiChat closes after dispatching a typed command. Open the prompt after that input event.
        GuideNhClientTaskScheduler.enqueue(() -> {
            if (client.thePlayer != sender || client.getNetHandler() != connection
                || client.currentScreen instanceof GuiYesNo) return;
            String label = ("/" + command + " " + String.join(" ", snapshot)).replaceAll("[§\\p{Cc}\\p{Cf}]", "");
            String visible = client.fontRenderer.trimStringToWidth(label, 300);
            var prompt = new GuideExportConfirmation(
                sender,
                connection,
                visible.equals(label) ? visible : visible + "...",
                () -> action.accept(snapshot));
            client.displayGuiScreen(prompt.dialog);
            prompt.dialog.func_146350_a(10);
        });
    }

    @Override
    public void confirmClicked(boolean confirmed, int id) {
        Minecraft client = Minecraft.getMinecraft();
        if (client.currentScreen != dialog) return;
        client.displayGuiScreen(null);
        if (!confirmed || client.thePlayer != sender || client.getNetHandler() != connection) return;
        try {
            export.run();
        } catch (RuntimeException error) {
            sender.addChatMessage(
                new ChatComponentTranslation(
                    GuidebookText.CommandExportFailure.getTranslationKey(),
                    error.getMessage()));
        }
    }
}
