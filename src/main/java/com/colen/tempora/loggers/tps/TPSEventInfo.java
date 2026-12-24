package com.colen.tempora.loggers.tps;

import static com.colen.tempora.utils.ChatUtils.ONE_DP;
import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;

import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

import com.colen.tempora.TemporaEvents;
import com.colen.tempora.chat.EventChat;
import com.colen.tempora.loggers.generic.GlobalEventInfo;
import com.colen.tempora.loggers.generic.column.Column;

// Server TPS over one logging interval, ending at the event's timestamp
public class TPSEventInfo extends GlobalEventInfo {

    // Ticks that ran per second of real time, 20 max. 1.1.0 and older took it from the mean tick time like /forge tps,
    // so their events say 20 even where the server froze
    @Column
    public double tps;

    @Column
    public double meanTickMs;

    // Slowest single tick, shows lag spikes the mean smooths over
    @Column
    public double maxTickMs;

    @Override
    public IChatComponent localiseText() {
        IChatComponent tpsText = new ChatComponentText(formatNumber(tps, ONE_DP));
        tpsText.getChatStyle()
            .setColor(
                tps >= 18 ? EnumChatFormatting.GREEN : tps >= 15 ? EnumChatFormatting.YELLOW : EnumChatFormatting.RED);

        return EventChat.line(
            "tempora.event.tps",
            EventChat.time(timestamp),
            tpsText,
            EventChat.text(formatNumber(meanTickMs, ONE_DP), EnumChatFormatting.WHITE),
            EventChat.text(formatNumber(maxTickMs, ONE_DP), EnumChatFormatting.WHITE));
    }

    @Override
    public String getLoggerName() {
        return TemporaEvents.TPS;
    }
}
