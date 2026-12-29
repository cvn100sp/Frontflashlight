package zte.a6.frontflashlight;

import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.os.Handler;
import android.os.Looper;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class FrontFlashlightTileService extends TileService {

    private static final String LED_NODE =
            "/sys/devices/soc/soc:gpio_leds/front_flashlight";

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    public void onStartListening() {
        super.onStartListening();

        Tile tile = getQsTile();
        if (tile != null) {
            tile.setLabel(getString(R.string.tile_front_flashlight));
            if (tile.getState() == Tile.STATE_UNAVAILABLE) {
                tile.setState(Tile.STATE_INACTIVE);
            }
            tile.updateTile();
        }
    }

    @Override
    public void onClick() {
        super.onClick();

        Tile tile = getQsTile();
        if (tile == null || tile.getState() == Tile.STATE_UNAVAILABLE) {
            return;
        }

        final boolean turnOn = tile.getState() != Tile.STATE_ACTIVE;

        tile.setState(Tile.STATE_UNAVAILABLE);
        tile.updateTile();

        executor.execute(() -> {
            final boolean success = writeLedState(turnOn);

            mainHandler.post(() -> {
                Tile currentTile = getQsTile();
                if (currentTile == null) {
                    return;
                }

                if (success) {
                    currentTile.setState(
                            turnOn ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE
                    );
                    currentTile.setLabel(
                            getString(turnOn ? R.string.tile_on : R.string.tile_off)
                    );
                } else {
                    currentTile.setState(Tile.STATE_INACTIVE);
                    currentTile.setLabel(getString(R.string.tile_root_error));
                }

                currentTile.updateTile();
            });
        });
    }

    private boolean writeLedState(boolean enabled) {
        String value = enabled ? "1" : "0";
        String command = "echo " + value + " > " + LED_NODE;

        try {
            Process process = new ProcessBuilder("su", "-c", command)
                    .redirectErrorStream(true)
                    .start();

            return process.waitFor() == 0;
        } catch (IOException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    @Override
    public void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
