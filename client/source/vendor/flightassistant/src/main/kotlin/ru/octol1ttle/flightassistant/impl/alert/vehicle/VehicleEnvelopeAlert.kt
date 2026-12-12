package ru.octol1ttle.flightassistant.impl.alert.vehicle

import net.minecraft.network.chat.Component
import ru.octol1ttle.flightassistant.api.alert.Alert
import ru.octol1ttle.flightassistant.api.alert.AlertData
import ru.octol1ttle.flightassistant.api.alert.ECAMAlert
import ru.octol1ttle.flightassistant.api.computer.ComputerBus
import ru.octol1ttle.flightassistant.api.util.extensions.cautionColor
import ru.octol1ttle.flightassistant.api.util.extensions.drawString
import ru.octol1ttle.flightassistant.api.util.extensions.FAGuiGraphics
import ru.octol1ttle.flightassistant.api.util.extensions.warningColor

/**
 * Mcoo fork: ECAM lines for the aircraft envelope warnings supplied by the platform.
 */
class VehicleEnvelopeAlert(computers: ComputerBus) : Alert(computers), ECAMAlert {
    override val data: AlertData = AlertData.MASTER_CAUTION

    override fun shouldActivate(): Boolean {
        return computers.envelope.overspeed || computers.envelope.altitudeExceeded || computers.envelope.engineOut
    }

    override fun render(guiGraphics: FAGuiGraphics, firstLineX: Int, otherLinesX: Int, firstLineY: Int): Int {
        var lines = 0
        var y = firstLineY
        if (computers.envelope.overspeed) {
            lines += guiGraphics.drawString(
                Component.translatable("alert.flightassistant.vehicle.overspeed"), firstLineX, y, warningColor)
            y += 10
        }
        if (computers.envelope.altitudeExceeded) {
            lines += guiGraphics.drawString(
                Component.translatable("alert.flightassistant.vehicle.altitude"), firstLineX, y, cautionColor)
            y += 10
        }
        if (computers.envelope.engineOut) {
            lines += guiGraphics.drawString(
                Component.translatable("alert.flightassistant.vehicle.engine_out"), firstLineX, y, warningColor)
        }
        return lines
    }
}
