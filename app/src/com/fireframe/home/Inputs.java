package com.fireframe.home;

import android.content.Context;
import android.content.Intent;
import android.media.tv.TvInputInfo;
import android.media.tv.TvInputManager;
import android.os.Build;
import android.view.View;
import android.widget.Toast;

import java.util.List;

// Only TVs that expose HDMI ports get an Inputs tile. Read the list again on OK in case the
// user has renamed a port or the system input service has restarted.
final class Inputs {
    private Inputs() {}

    static List<HdmiPorts.Port> available(Context context) {
        HdmiPorts ports = new HdmiPorts();
        try {
            TvInputManager manager = (TvInputManager) context.getSystemService(Context.TV_INPUT_SERVICE);
            if (manager == null) return ports.list();
            for (TvInputInfo input : manager.getTvInputList()) {
                if (input.getType() != TvInputInfo.TYPE_HDMI || !input.isPassthroughInput()) continue;
                CharSequence name = null;
                boolean hidden = false;
                try {
                    if (Build.VERSION.SDK_INT >= 24) {
                        hidden = input.isHidden(context);
                        name = input.loadCustomLabel(context);
                    }
                    if (name == null || name.length() == 0) name = input.loadLabel(context);
                } catch (RuntimeException ignored) {
                    // Some manufacturers restrict access to input labels.
                }
                ports.add(input.getId(), input.getParentId(), hidden, name);
            }
        } catch (RuntimeException ignored) {
            // No usable input service on this device.
        }
        return ports.list();
    }

    static void choose(HomeScreen screen, View anchor) {
        List<HdmiPorts.Port> ports = available(screen.ctx);
        if (ports.isEmpty()) {
            Toast.makeText(screen.ctx, L.t("No HDMI inputs found"), Toast.LENGTH_SHORT).show();
            return;
        }
        String[] labels = new String[ports.size()];
        for (int i = 0; i < labels.length; i++) labels[i] = ports.get(i).label;
        screen.menu(anchor, labels, which -> {
            HdmiPorts.Port port = ports.get(which);
            Intent intent = new Intent(screen.ctx, InputActivity.class)
                    .putExtra(TvInputInfo.EXTRA_INPUT_ID, port.id).putExtra("label", port.label);
            if (screen.start(intent)) {
                screen.noteRecent(HdmiPorts.TILE);
                HomeService.hideOverlay();
            } else {
                Toast.makeText(screen.ctx, L.t("Couldn't open that"), Toast.LENGTH_SHORT).show();
            }
        });
    }
}
