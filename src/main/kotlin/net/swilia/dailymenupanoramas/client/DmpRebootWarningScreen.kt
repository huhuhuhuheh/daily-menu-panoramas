package net.swilia.dailymenupanoramas.client

//? if <26.1 {
import net.minecraft.client.gui.screen.ConfirmScreen
import net.minecraft.client.gui.widget.ButtonWidget
import net.minecraft.client.gui.widget.DirectionalLayoutWidget
import net.minecraft.text.Text

class DmpRebootWarningScreen(
    title: Text,
    message: Text,
    private val onCloseGame: () -> Unit,
    private val onLater: () -> Unit,
    private val onDisable: () -> Unit
) : ConfirmScreen(
    { onLater() },
    title,
    message,
    Text.translatable("text.daily_menu_panoramas.config.reboot.close_game"),
    Text.translatable("text.daily_menu_panoramas.config.reboot.later")
) {
    //? if <1.21.6 {
    protected override fun addButtons(y: Int) {
        addButton(ButtonWidget.builder(yesText) { onCloseGame() }.dimensions(width / 2 - 155, y, 150, 20).build())
        addButton(ButtonWidget.builder(noText) { onLater() }.dimensions(width / 2 + 5, y, 150, 20).build())
        addButton(
            ButtonWidget.builder(Text.translatable("text.daily_menu_panoramas.config.reboot.disable")) {
                onDisable()
            }.dimensions(width / 2 - 75, y + 28, 150, 20).build()
        )
    }
    //?} else {
    /*protected override fun addButtons(buttonLayout: DirectionalLayoutWidget) {
        buttonLayout.add(ButtonWidget.builder(yesText) { onCloseGame() }.build())
        buttonLayout.add(ButtonWidget.builder(noText) { onLater() }.build())
        buttonLayout.add(
            ButtonWidget.builder(Text.translatable("text.daily_menu_panoramas.config.reboot.disable")) {
                onDisable()
            }.build()
        )
    }
    *///?}
}
//?}