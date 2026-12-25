package app.hieu.extension;

import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.widget.Toast;

/**
 * Runtime GmsCore support hooks, injected into the patched app.
 */
@SuppressWarnings("unused")
public class GmsCoreSupportPatch {

    private static final String LEGACY_GMS_CORE_PACKAGE = "app.revanced.android.gms";

    private static String getOriginalPackageName() {
        return null;
    }

    private static String getGmsCoreVendorGroupId() {
        return "app.morphe";
    }

    public static void checkGmsCore(Context context) {
        try {
            String originalPackageName = getOriginalPackageName();
            if (originalPackageName != null &&
                    originalPackageName.equals(context.getPackageName())) {
                return;
            }

            String gmsCoreVendor = getGmsCoreVendorGroupId();
            String gmsCorePackage = gmsCoreVendor.endsWith(".android.gms")
                    ? gmsCoreVendor
                    : gmsCoreVendor + ".android.gms";

            PackageManager packageManager = context.getPackageManager();
            try {
                packageManager.getPackageInfo(gmsCorePackage, PackageManager.GET_ACTIVITIES);
            } catch (PackageManager.NameNotFoundException e) {
                String message;
                if (!LEGACY_GMS_CORE_PACKAGE.equals(gmsCorePackage) &&
                        isPackageInstalled(packageManager, LEGACY_GMS_CORE_PACKAGE)) {
                    message = "Morphe MicroG (" + gmsCorePackage + ") is required. " +
                            "Legacy MicroG (" + LEGACY_GMS_CORE_PACKAGE + ") is no longer supported.";
                } else {
                    message = "Morphe MicroG (" + gmsCorePackage + ") is not installed. " +
                            "Google sign-in will not work.";
                }
                Toast.makeText(context, message, Toast.LENGTH_LONG).show();
            }
        } catch (Exception ignored) {}
    }

    private static boolean isPackageInstalled(PackageManager packageManager, String packageName) {
        try {
            packageManager.getPackageInfo(packageName, PackageManager.GET_ACTIVITIES);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    public static void checkGmsCore(Activity activity) {
        checkGmsCore((Context) activity);
    }
}
