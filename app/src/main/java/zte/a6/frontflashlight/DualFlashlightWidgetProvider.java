package zte.a6.frontflashlight;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

/** A single widget with independent controls for the front LED and rear camera flash. */
public final class DualFlashlightWidgetProvider extends AppWidgetProvider {

    private static final String ACTION_FRONT =
            "zte.a6.frontflashlight.action.DUAL_FRONT_TOGGLE";

    @Override
    public void onUpdate(
            Context context,
            AppWidgetManager manager,
            int[] appWidgetIds
    ) {
        for (int appWidgetId : appWidgetIds) {
            RemoteViews views = new RemoteViews(
                    context.getPackageName(),
                    R.layout.widget_dual_flashlight
            );

            Intent frontIntent = new Intent(context, FrontFlashlightWidgetProvider.class)
                    .setAction("zte.a6.frontflashlight.action.WIDGET_TOGGLE");
            PendingIntent frontPendingIntent = PendingIntent.getBroadcast(
                    context,
                    appWidgetId * 2,
                    frontIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );
            views.setOnClickPendingIntent(R.id.dual_front_button, frontPendingIntent);

            Intent rearIntent = new Intent(
                    context,
                    RearFlashlightPermissionActivity.class
            );
            PendingIntent rearPendingIntent = PendingIntent.getActivity(
                    context,
                    appWidgetId * 2 + 1,
                    rearIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );
            views.setOnClickPendingIntent(R.id.dual_rear_button, rearPendingIntent);

            manager.updateAppWidget(appWidgetId, views);
        }
    }

    public static void refresh(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        ComponentName component = new ComponentName(
                context,
                DualFlashlightWidgetProvider.class
        );
        int[] ids = manager.getAppWidgetIds(component);
        if (ids.length > 0) {
            new DualFlashlightWidgetProvider().onUpdate(context, manager, ids);
        }
    }
}
