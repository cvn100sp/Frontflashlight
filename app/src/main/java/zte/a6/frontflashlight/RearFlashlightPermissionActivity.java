package zte.a6.frontflashlight;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.os.Bundle;
import android.widget.Toast;

public final class RearFlashlightPermissionActivity extends Activity {

    private static final int REQUEST_CAMERA = 41;
    private static final String PREFS = "rear_flashlight_widget";
    private static final String KEY_ENABLED = "enabled";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (checkSelfPermission(Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                    new String[]{Manifest.permission.CAMERA},
                    REQUEST_CAMERA
            );
            return;
        }

        toggleTorch();
        finish();
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == REQUEST_CAMERA
                && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            toggleTorch();
        } else {
            Toast.makeText(
                    this,
                    R.string.rear_camera_permission_denied,
                    Toast.LENGTH_SHORT
            ).show();
        }
        finish();
    }

    private void toggleTorch() {
        CameraManager cameraManager =
                (CameraManager) getSystemService(Context.CAMERA_SERVICE);
        SharedPreferences preferences =
                getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        boolean enabled = !preferences.getBoolean(KEY_ENABLED, false);

        try {
            String cameraId = findFlashCamera(cameraManager);
            if (cameraId == null) {
                Toast.makeText(this, R.string.rear_flash_unavailable, Toast.LENGTH_SHORT)
                        .show();
                return;
            }

            cameraManager.setTorchMode(cameraId, enabled);
            preferences.edit().putBoolean(KEY_ENABLED, enabled).apply();
        } catch (CameraAccessException | SecurityException | IllegalArgumentException e) {
            Toast.makeText(this, R.string.rear_flash_error, Toast.LENGTH_SHORT).show();
        }
    }

    private String findFlashCamera(CameraManager cameraManager)
            throws CameraAccessException {
        String fallbackCameraId = null;

        for (String cameraId : cameraManager.getCameraIdList()) {
            CameraCharacteristics characteristics =
                    cameraManager.getCameraCharacteristics(cameraId);
            Boolean hasFlash =
                    characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);

            if (!Boolean.TRUE.equals(hasFlash)) {
                continue;
            }

            if (fallbackCameraId == null) {
                fallbackCameraId = cameraId;
            }

            Integer lensFacing =
                    characteristics.get(CameraCharacteristics.LENS_FACING);
            if (lensFacing != null
                    && lensFacing == CameraCharacteristics.LENS_FACING_BACK) {
                return cameraId;
            }
        }

        return fallbackCameraId;
    }
}
