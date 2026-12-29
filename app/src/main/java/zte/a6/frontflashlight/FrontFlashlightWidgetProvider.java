package zte.a6.frontflashlight;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.RemoteViews;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Home-screen widget for the extended front LED.
 *
 * The LED state is cached locally because the sysfs node is not guaranteed
 * to be readable by an unprivileged application.
 */
public final class FrontFlashlightWidgetProvider extends AppWidgetProvider {

    private static final String ACTION_TOGGLE =
            "zte.a6.frontflashlight.action.WIDGET_TOGGLE";
    private static final String PREFS = "front_flashlight_widget";
    private static final String KEY_ENABLED = "enabled";
    private static final String KEY_ERROR = "error";
    private static final String LED_NODE =
            "/sys/devices/soc/soc:gpio_leds/front_flashlight";

    private static final ExecutorService EXECUTOR =
            Executors.newSingleThreadExecutor();

    @Override
    public void onUpdate(
            Context context,
            AppWidgetManager manager,
            int[] appWidgetIds
    ) {
        for (int appWidgetId : appWidgetIds) {
            updateWidget(context, manager, appWidgetId);
        }
    }

    @Override
    public void onAppWidgetOptionsChanged(
            Context context,
            AppWidgetManager manager,
            int appWidgetId,
            Bundle newOptions
    ) {
        updateWidget(context, manager, appWidgetId);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);

        if (!ACTION_TOGGLE.equals(intent.getAction())) {
            return;
        }

        final PendingResult pendingResult = goAsync();
        EXECUTOR.execute(() -> {
            SharedPreferences prefs =
                    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            boolean turnOn = !prefs.getBoolean(KEY_ENABLED, false);
            boolean success = writeLedState(turnOn);

            prefs.edit()
                    .putBoolean(KEY_ERROR, !success)
                    .apply();

            if (success) {
                prefs.edit().putBoolean(KEY_ENABLED, turnOn).apply();
            }

            updateAllWidgets(context);
            pendingResult.finish();
        });
    }

    private static boolean writeLedState(boolean enabled) {
        String command = "echo " + (enabled ? "1" : "0") + " > " + LED_NODE;

        try {
            Process process = new ProcessBuilder("su", "-c", command)
                    .redirectErrorStream(true)
                    .start();
            return process.waitFor() == 0;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    private static void updateAllWidgets(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(
                new ComponentName(context, FrontFlashlightWidgetProvider.class)
        );
        for (int id : ids) {
            updateWidget(context, manager, id);
        }
    }

    private static void updateWidget(
            Context context,
            AppWidgetManager manager,
            int appWidgetId
    ) {
        SharedPreferences prefs =
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        boolean enabled = prefs.getBoolean(KEY_ENABLED, false);
        boolean error = prefs.getBoolean(KEY_ERROR, false);

        RemoteViews views = new RemoteViews(
                context.getPackageName(),
                R.layout.widget_front_flashlight
        );

        views.setTextViewText(R.id.widget_status,
                context.getString(error
                        ? R.string.widget_error
                        : enabled ? R.string.widget_on : R.string.widget_off));

        views.setTextViewText(R.id.widget_toggle,
                context.getString(enabled
                        ? R.string.widget_turn_off
                        : R.string.widget_turn_on));

        Intent intent = new Intent(context, FrontFlashlightWidgetProvider.class)
                .setAction(ACTION_TOGGLE);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        views.setOnClickPendingIntent(R.id.widget_toggle, pendingIntent);

        manager.updateAppWidget(appWidgetId, views);
    }
}
