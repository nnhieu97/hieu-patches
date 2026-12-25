package app.hieu.patches.photos

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.resourcePatch
import app.morphe.patcher.patch.bytecodePatch
import app.hieu.patches.shared.Constants.COMPATIBILITY_GOOGLE_PHOTOS
import app.hieu.patches.shared.IsGooglePlayServicesAvailableFingerprint
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction21c
import com.android.tools.smali.dexlib2.iface.ClassDef
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction21c
import com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction35c
import com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction3rc
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.StringReference
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableStringReference
import org.w3c.dom.Element

private const val ORIGINAL_PACKAGE_NAME = "com.google.android.apps.photos"
private const val DEFAULT_PATCHED_PACKAGE_NAME = "app.morphe.android.apps.photos"
private const val GMS_CORE_VENDOR_GROUP = "app.morphe"
private const val GMS_CORE_PACKAGE = "$GMS_CORE_VENDOR_GROUP.android.gms"
private const val LEGACY_MARS_AUTHORITY = "app.revanced.android.apps.photos.api.mars"
private const val EXTENSION_CLASS = "Lapp/hieu/extension/GmsCoreSupportPatch;"
private var resolvedPackageName = DEFAULT_PATCHED_PACKAGE_NAME
private var resolvedMarsAuthority = marsAuthorityFor(DEFAULT_PATCHED_PACKAGE_NAME)

private val GMS_PERMISSIONS = setOf(
    "com.google.android.c2dm.permission.RECEIVE",
    "com.google.android.c2dm.permission.SEND",
    "com.google.android.gms.auth.api.phone.permission.SEND",
    "com.google.android.gms.auth.permission.GOOGLE_ACCOUNT_CHANGE",
    "com.google.android.gms.locationsharingreporter.periodic.STATUS_UPDATE",
    "com.google.android.gms.permission.ACTIVITY_RECOGNITION",
    "com.google.android.gms.permission.AD_ID",
    "com.google.android.gms.permission.AD_ID_NOTIFICATION",
    "com.google.android.gms.permission.CAR_FUEL",
    "com.google.android.gms.permission.CAR_INFORMATION",
    "com.google.android.gms.permission.CAR_MILEAGE",
    "com.google.android.gms.permission.CAR_SPEED",
    "com.google.android.gms.permission.CAR_VENDOR_EXTENSION",
    "com.google.android.googleapps.permission.GOOGLE_AUTH",
    "com.google.android.googleapps.permission.GOOGLE_AUTH.cp",
    "com.google.android.googleapps.permission.GOOGLE_AUTH.local",
    "com.google.android.googleapps.permission.GOOGLE_AUTH.mail",
    "com.google.android.googleapps.permission.GOOGLE_AUTH.writely",
    "com.google.android.gtalkservice.permission.GTALK_SERVICE",
    "com.google.android.providers.gsf.permission.READ_GSERVICES",
)

private val GMS_AUTHORITIES = setOf(
    "com.google.android.gms.auth.accounts",
    "com.google.android.gms.chimera",
    "com.google.android.gms.fonts",
    "com.google.android.gms.phenotype",
    "com.google.android.gsf.gservices",
    "com.google.android.gsf.subscribedfeeds",
    "com.google.settings",
)

private val GMS_ACTIONS = setOf(
    "com.google.android.c2dm.intent.RECEIVE",
    "com.google.android.c2dm.intent.REGISTER",
    "com.google.android.c2dm.intent.REGISTRATION",
    "com.google.android.c2dm.intent.UNREGISTER",
    "com.google.android.contextmanager.service.ContextManagerService.START",
    "com.google.android.gcm.intent.SEND",
    "com.google.android.gms.accounts.ACCOUNT_SERVICE",
    "com.google.android.gms.accountsettings.ACCOUNT_PREFERENCES_SETTINGS",
    "com.google.android.gms.accountsettings.action.BROWSE_SETTINGS",
    "com.google.android.gms.accountsettings.action.VIEW_SETTINGS",
    "com.google.android.gms.accountsettings.MY_ACCOUNT",
    "com.google.android.gms.accountsettings.PRIVACY_SETTINGS",
    "com.google.android.gms.accountsettings.SECURITY_SETTINGS",
    "com.google.android.gms.ads.gservice.START",
    "com.google.android.gms.ads.identifier.service.EVENT_ATTESTATION",
    "com.google.android.gms.ads.service.CACHE",
    "com.google.android.gms.ads.service.CONSENT_LOOKUP",
    "com.google.android.gms.ads.service.HTTP",
    "com.google.android.gms.analytics.service.START",
    "com.google.android.gms.appstate.service.START",
    "com.google.android.gms.appusage.service.START",
    "com.google.android.gms.asterism.service.START",
    "com.google.android.gms.audiomodem.service.AudioModemService.START",
    "com.google.android.gms.audit.service.START",
    "com.google.android.gms.auth.account.authapi.START",
    "com.google.android.gms.auth.account.authenticator.auto.service.START",
    "com.google.android.gms.auth.account.authenticator.chromeos.START",
    "com.google.android.gms.auth.account.authenticator.tv.service.START",
    "com.google.android.gms.auth.account.data.service.START",
    "com.google.android.gms.auth.api.credentials.service.START",
    "com.google.android.gms.auth.api.identity.service.authorization.START",
    "com.google.android.gms.auth.api.identity.service.credentialsaving.START",
    "com.google.android.gms.auth.api.identity.service.signin.START",
    "com.google.android.gms.auth.api.phone.service.InternalService.START",
    "com.google.android.gms.auth.api.signin.service.START",
    "com.google.android.gms.auth.be.appcert.AppCertService",
    "com.google.android.gms.auth.blockstore.service.START",
    "com.google.android.gms.auth.config.service.START",
    "com.google.android.gms.auth.cryptauth.cryptauthservice.START",
    "com.google.android.gms.auth.GOOGLE_SIGN_IN",
    "com.google.android.gms.auth.login.LOGIN",
    "com.google.android.gms.auth.proximity.devicesyncservice.START",
    "com.google.android.gms.auth.proximity.securechannelservice.START",
    "com.google.android.gms.auth.proximity.START",
    "com.google.android.gms.auth.service.START",
    "com.google.android.gms.backup.ACTION_BACKUP_SETTINGS",
    "com.google.android.gms.backup.G1_BACKUP",
    "com.google.android.gms.backup.G1_RESTORE",
    "com.google.android.gms.backup.GMS_MODULE_RESTORE",
    "com.google.android.gms.beacon.internal.IBleService.START",
    "com.google.android.gms.car.service.START",
    "com.google.android.gms.carrierauth.service.START",
    "com.google.android.gms.cast.firstparty.START",
    "com.google.android.gms.cast.remote_display.service.START",
    "com.google.android.gms.cast.service.BIND_CAST_DEVICE_CONTROLLER_SERVICE",
    "com.google.android.gms.cast_mirroring.service.START",
    "com.google.android.gms.checkin.BIND_TO_SERVICE",
    "com.google.android.gms.chromesync.service.START",
    "com.google.android.gms.clearcut.bootcount.service.START",
    "com.google.android.gms.clearcut.service.START",
    "com.google.android.gms.common.account.CHOOSE_ACCOUNT",
    "com.google.android.gms.common.download.START",
    "com.google.android.gms.common.service.START",
    "com.google.android.gms.common.telemetry.service.START",
    "com.google.android.gms.config.START",
    "com.google.android.gms.constellation.service.START",
    "com.google.android.gms.credential.manager.service.firstparty.START",
    "com.google.android.gms.deviceconnection.service.START",
    "com.google.android.gms.drive.ApiService.RESET_AFTER_BOOT",
    "com.google.android.gms.drive.ApiService.START",
    "com.google.android.gms.drive.ApiService.STOP",
    "com.google.android.gms.droidguard.service.INIT",
    "com.google.android.gms.droidguard.service.PING",
    "com.google.android.gms.droidguard.service.START",
    "com.google.android.gms.enterprise.loader.service.START",
    "com.google.android.gms.facs.cache.service.START",
    "com.google.android.gms.facs.internal.service.START",
    "com.google.android.gms.feedback.internal.IFeedbackService",
    "com.google.android.gms.fido.credentialstore.internal_service.START",
    "com.google.android.gms.fido.fido2.privileged.START",
    "com.google.android.gms.fido.fido2.regular.START",
    "com.google.android.gms.fido.fido2.zeroparty.START",
    "com.google.android.gms.fido.sourcedevice.service.START",
    "com.google.android.gms.fido.targetdevice.internal_service.START",
    "com.google.android.gms.fido.u2f.privileged.START",
    "com.google.android.gms.fido.u2f.thirdparty.START",
    "com.google.android.gms.fido.u2f.zeroparty.START",
    "com.google.android.gms.fitness.BleApi",
    "com.google.android.gms.fitness.ConfigApi",
    "com.google.android.gms.fitness.GoalsApi",
    "com.google.android.gms.fitness.GoogleFitnessService.START",
    "com.google.android.gms.fitness.HistoryApi",
    "com.google.android.gms.fitness.InternalApi",
    "com.google.android.gms.fitness.RecordingApi",
    "com.google.android.gms.fitness.SensorsApi",
    "com.google.android.gms.fitness.SessionsApi",
    "com.google.android.gms.fonts.service.START",
    "com.google.android.gms.freighter.service.START",
    "com.google.android.gms.games.internal.connect.service.START",
    "com.google.android.gms.games.PLAY_GAMES_UPGRADE",
    "com.google.android.gms.games.service.START",
    "com.google.android.gms.gass.START",
    "com.google.android.gms.gmscompliance.service.START",
    "com.google.android.gms.googlehelp.HELP",
    "com.google.android.gms.googlehelp.service.GoogleHelpService.START",
    "com.google.android.gms.growth.service.START",
    "com.google.android.gms.herrevad.services.LightweightNetworkQualityAndroidService.START",
    "com.google.android.gms.icing.INDEX_SERVICE",
    "com.google.android.gms.icing.LIGHTWEIGHT_INDEX_SERVICE",
    "com.google.android.gms.identity.service.BIND",
    "com.google.android.gms.inappreach.service.START",
    "com.google.android.gms.instantapps.START",
    "com.google.android.gms.kids.service.START",
    "com.google.android.gms.languageprofile.service.START",
    "com.google.android.gms.learning.internal.dynamitesupport.START",
    "com.google.android.gms.learning.intservice.START",
    "com.google.android.gms.learning.predictor.START",
    "com.google.android.gms.learning.trainer.START",
    "com.google.android.gms.learning.training.background.START",
    "com.google.android.gms.location.places.GeoDataApi",
    "com.google.android.gms.location.places.PlaceDetectionApi",
    "com.google.android.gms.location.places.PlacesApi",
    "com.google.android.gms.location.places.ui.PICK_PLACE",
    "com.google.android.gms.location.reporting.service.START",
    "com.google.android.gms.location.settings.LOCATION_HISTORY",
    "com.google.android.gms.location.settings.LOCATION_REPORTING_SETTINGS",
    "com.google.android.gms.locationsharing.api.START",
    "com.google.android.gms.locationsharingreporter.service.START",
    "com.google.android.gms.lockbox.service.START",
    "com.google.android.gms.matchstick.lighter.service.START",
    "com.google.android.gms.mdm.services.DeviceManagerApiService.START",
    "com.google.android.gms.mdm.services.START",
    "com.google.android.gms.mdns.service.START",
    "com.google.android.gms.measurement.START",
    "com.google.android.gms.nearby.bootstrap.service.NearbyBootstrapService.START",
    "com.google.android.gms.nearby.connection.service.START",
    "com.google.android.gms.nearby.fastpair.START",
    "com.google.android.gms.nearby.messages.service.NearbyMessagesService.START",
    "com.google.android.gms.nearby.sharing.service.NearbySharingService.START",
    "com.google.android.gms.nearby.sharing.START_SERVICE",
    "com.google.android.gms.notifications.service.START",
    "com.google.android.gms.ocr.service.internal.START",
    "com.google.android.gms.ocr.service.START",
    "com.google.android.gms.oss.licenses.service.START",
    "com.google.android.gms.payse.service.BIND",
    "com.google.android.gms.people.contactssync.service.START",
    "com.google.android.gms.people.service.START",
    "com.google.android.gms.phenotype.service.START",
    "com.google.android.gms.photos.autobackup.service.START",
    "com.google.android.gms.playlog.service.START",
    "com.google.android.gms.plus.service.default.INTENT",
    "com.google.android.gms.plus.service.image.INTENT",
    "com.google.android.gms.plus.service.internal.START",
    "com.google.android.gms.plus.service.START",
    "com.google.android.gms.potokens.service.START",
    "com.google.android.gms.pseudonymous.service.START",
    "com.google.android.gms.rcs.START",
    "com.google.android.gms.reminders.service.START",
    "com.google.android.gms.romanesco.MODULE_BACKUP_AGENT",
    "com.google.android.gms.romanesco.service.START",
    "com.google.android.gms.safetynet.service.START",
    "com.google.android.gms.scheduler.ACTION_PROXY_SCHEDULE",
    "com.google.android.gms.search.service.SEARCH_AUTH_START",
    "com.google.android.gms.semanticlocation.service.START_ODLH",
    "com.google.android.gms.semanticlocationhistory.service.START",
    "com.google.android.gms.sesame.service.BIND",
    "com.google.android.gms.settings.EXPOSURE_NOTIFICATION_SETTINGS",
    "com.google.android.gms.setup.auth.SecondDeviceAuth.START",
    "com.google.android.gms.signin.service.START",
    "com.google.android.gms.smartdevice.d2d.SourceDeviceService.START",
    "com.google.android.gms.smartdevice.d2d.TargetDeviceService.START",
    "com.google.android.gms.smartdevice.directtransfer.SourceDirectTransferService.START",
    "com.google.android.gms.smartdevice.directtransfer.TargetDirectTransferService.START",
    "com.google.android.gms.smartdevice.postsetup.PostSetupService.START",
    "com.google.android.gms.smartdevice.setup.accounts.AccountsService.START",
    "com.google.android.gms.smartdevice.wifi.START_WIFI_HELPER_SERVICE",
    "com.google.android.gms.social.location.activity.service.START",
    "com.google.android.gms.speech.service.START",
    "com.google.android.gms.statementservice.EXECUTE",
    "com.google.android.gms.stats.ACTION_UPLOAD_DROPBOX_ENTRIES",
    "com.google.android.gms.tapandpay.service.BIND",
    "com.google.android.gms.telephonyspam.service.START",
    "com.google.android.gms.testsupport.service.START",
    "com.google.android.gms.thunderbird.service.START",
    "com.google.android.gms.trustagent.BridgeApi.START",
    "com.google.android.gms.trustagent.StateApi.START",
    "com.google.android.gms.trustagent.trustlet.trustletmanagerservice.BIND",
    "com.google.android.gms.trustlet.bluetooth.service.BIND",
    "com.google.android.gms.trustlet.connectionlessble.service.BIND",
    "com.google.android.gms.trustlet.face.service.BIND",
    "com.google.android.gms.trustlet.nfc.service.BIND",
    "com.google.android.gms.trustlet.onbody.service.BIND",
    "com.google.android.gms.trustlet.place.service.BIND",
    "com.google.android.gms.trustlet.voiceunlock.service.BIND",
    "com.google.android.gms.udc.service.START",
    "com.google.android.gms.update.START_API_SERVICE",
    "com.google.android.gms.update.START_SERVICE",
    "com.google.android.gms.update.START_SINGLE_USER_API_SERVICE",
    "com.google.android.gms.update.START_TV_API_SERVICE",
    "com.google.android.gms.usagereporting.service.START",
    "com.google.android.gms.userlocation.service.START",
    "com.google.android.gms.vehicle.cabin.service.START",
    "com.google.android.gms.vehicle.climate.service.START",
    "com.google.android.gms.vehicle.info.service.START",
    "com.google.android.gms.wallet.firstparty.ACTION_PURCHASE_MANAGER",
    "com.google.android.gms.wallet.service.BIND",
    "com.google.android.gms.walletp2p.service.firstparty.BIND",
    "com.google.android.gms.walletp2p.service.zeroparty.BIND",
    "com.google.android.gms.wearable.BIND",
    "com.google.android.gms.wearable.BIND_LISTENER",
    "com.google.android.gms.wearable.DATA_CHANGED",
    "com.google.android.gms.wearable.MESSAGE_RECEIVED",
    "com.google.android.gms.wearable.NODE_CHANGED",
    "com.google.android.gsf.action.GET_GLS",
    "com.google.android.location.internal.GoogleLocationManagerService",
    "com.google.android.location.settings.LOCATION_REPORTING_SETTINGS",
    "com.google.android.mdd.service.START",
    "com.google.android.mdh.service.listener.START",
    "com.google.android.mdh.service.START",
    "com.google.android.mobstore.service.START",
    "com.google.iid.TOKEN_REQUEST",
)

private val GMS_STRING_REPLACEMENTS: Map<String, String> = buildMap {
    put("com.google", GMS_CORE_VENDOR_GROUP)
    put("com.google.android.gms", GMS_CORE_PACKAGE)
    put("subscribedfeeds", "$GMS_CORE_VENDOR_GROUP.android.gsf.subscribedfeeds")
    (GMS_PERMISSIONS + GMS_AUTHORITIES + GMS_ACTIONS).forEach { from ->
        put(from, from.replace("com.google", GMS_CORE_VENDOR_GROUP))
    }
}

private val APP_PERMISSIONS = setOf(
    "$ORIGINAL_PACKAGE_NAME.permission.C2D_MESSAGE",
    "$ORIGINAL_PACKAGE_NAME.permission.SEARCH_IN_PHOTOS",
    "$ORIGINAL_PACKAGE_NAME.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION",
)

private val APP_AUTHORITIES = setOf(
    "$ORIGINAL_PACKAGE_NAME.backup.apiservice.status.BackupStatusContentProvider",
    "$ORIGINAL_PACKAGE_NAME.cloudpicker",
    "$ORIGINAL_PACKAGE_NAME.contentprovider",
    "$ORIGINAL_PACKAGE_NAME.freeable_space",
    "$ORIGINAL_PACKAGE_NAME.editor.contentprovider",
    "$ORIGINAL_PACKAGE_NAME.fileprovider",
    "$ORIGINAL_PACKAGE_NAME.mars.contentprovider.local_locked_media",
    "$ORIGINAL_PACKAGE_NAME.memories",
    "$ORIGINAL_PACKAGE_NAME.partnercontentprovider",
    "$ORIGINAL_PACKAGE_NAME.photoeditor.cachedfileprovider",
    "$ORIGINAL_PACKAGE_NAME.photoeditor.localeditcontentprovider",
    "$ORIGINAL_PACKAGE_NAME.photoeditor.renderedimagecontentprovider",
    "$ORIGINAL_PACKAGE_NAME.photoprovider",
    "$ORIGINAL_PACKAGE_NAME.SharouselContentProvider",
    "$ORIGINAL_PACKAGE_NAME.mlkitinitprovider",
    "$ORIGINAL_PACKAGE_NAME.chime_sdk_file_provider",
)

private val GooglePhotosHomeActivityOnCreateFingerprint = Fingerprint(
    definingClass = "Lcom/google/android/apps/photos/home/HomeActivity;",
    name = "onCreate",
    returnType = "V",
    parameters = listOf("Landroid/os/Bundle;"),
)

private val GmsCoreVendorGroupFingerprint = Fingerprint(
    custom = { method: Method, classDef: ClassDef ->
        classDef.type == EXTENSION_CLASS && method.name == "getGmsCoreVendorGroupId"
    },
)

private val OriginalPackageNameFingerprint = Fingerprint(
    custom = { method: Method, classDef: ClassDef ->
        classDef.type == EXTENSION_CLASS && method.name == "getOriginalPackageName"
    },
)

// NOTE: GooglePlayUtilityFingerprint was removed in 7.86 â€” the "MetadataValueReader" and
// "This should never happen." string anchors are no longer present in the DEX.
// The method was already guarded with methodOrNull so its absence was safe; it has been
// deleted entirely to avoid a misleading dead declaration.

private val ServiceCheckFingerprint = Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "V",
    parameters = listOf("L", "I"),
    strings = listOf("Google Play Services not available"),
)

// Based on RookieEnough/De-Vanced Google Photos GmsCore support patch.
@Suppress("unused")
val googlePhotosGmsCoreSupportPatch = bytecodePatch(
    name = "GmsCore support",
    description = "Adds MicroG/GmsCore support metadata for Google Photos.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_GOOGLE_PHOTOS)
    extendWith("extensions/extension.mpe")

    dependsOn(
        resourcePatch {
            finalize {
                document("AndroidManifest.xml").use { document ->
                    val manifestPackage = (document.getElementsByTagName("manifest").item(0) as Element)
                        .getAttribute("package")
                    resolvedPackageName = if (manifestPackage == ORIGINAL_PACKAGE_NAME) {
                        DEFAULT_PATCHED_PACKAGE_NAME
                    } else {
                        manifestPackage
                    }
                    resolvedMarsAuthority = marsAuthorityFor(resolvedPackageName)
                }

                val manifest = get("AndroidManifest.xml")

                // Only replace ORIGINAL_PACKAGE_NAME occurrences when the manifest still contains
                // the original package name.  If ChangePackageNamePatch ran first it already
                // rewrote every occurrence to resolvedPackageName; doing the replacement again
                // would produce a doubled suffix (e.g. "â€¦photos.xl" â†’ "â€¦photos.xl.xl") because
                // resolvedPackageName itself starts with ORIGINAL_PACKAGE_NAME.
                val packageAlreadyChanged = resolvedPackageName != ORIGINAL_PACKAGE_NAME &&
                    resolvedPackageName != DEFAULT_PATCHED_PACKAGE_NAME

                val transformations = buildMap {
                    if (!packageAlreadyChanged) {
                        // ChangePackageNamePatch did not run â€” we handle the renaming here.
                        put("package=\"$ORIGINAL_PACKAGE_NAME", "package=\"$resolvedPackageName")
                        put("android:authorities=\"$ORIGINAL_PACKAGE_NAME", "android:authorities=\"$resolvedPackageName")
                        put("$ORIGINAL_PACKAGE_NAME.permission.C2D_MESSAGE", "$resolvedPackageName.permission.C2D_MESSAGE")
                        put("$ORIGINAL_PACKAGE_NAME.permission.SEARCH_IN_PHOTOS", "$resolvedPackageName.permission.SEARCH_IN_PHOTOS")
                        put(
                            "$ORIGINAL_PACKAGE_NAME.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION",
                            "$resolvedPackageName.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION",
                        )
                    }
                    // GMS / c2dm / mars rewrites are always applied regardless of package-rename state.
                    put("com.google.android.c2dm", "$GMS_CORE_VENDOR_GROUP.android.c2dm")
                    put("com.google.android.libraries.photos.api.mars", resolvedMarsAuthority)
                    put(LEGACY_MARS_AUTHORITY, resolvedMarsAuthority)
                }

                manifest.writeText(
                    transformations.entries.fold(manifest.readText()) { acc, (from, to) ->
                        acc.replace(from, to)
                    },
                )

                document("AndroidManifest.xml").use { document ->
                    val manifestNode = document.getElementsByTagName("manifest").item(0) as Element
                    val applicationNode = document.getElementsByTagName("application").item(0) as Element

                    // Rewrite GMS uses-permissions in the manifest to the vendor namespace so they
                    // match the DEX rewrite (ReVanced parity â€” previously only c2dm was rewritten).
                    (0 until document.getElementsByTagName("uses-permission").length)
                        .mapNotNull { document.getElementsByTagName("uses-permission").item(it) as? Element }
                        .forEach { el ->
                            val name = el.getAttribute("android:name").takeIf { it.isNotBlank() } ?: return@forEach
                            GMS_STRING_REPLACEMENTS[name]?.let { el.setAttribute("android:name", it) }
                        }

                    val queryPackages = document.getElementsByTagName("package")
                    for (index in 0 until queryPackages.length) {
                        val queryPackage = queryPackages.item(index) as? Element ?: continue
                        val name = queryPackage.getAttribute("android:name")
                        if (name == "com.google.android.gms" || name.startsWith("com.google.android.gms.")) {
                            queryPackage.setAttribute("android:name", name.replace("com.google", GMS_CORE_VENDOR_GROUP))
                        }
                    }

                    val queriesNode = (document.getElementsByTagName("queries").item(0) as? Element)
                        ?: document.createElement("queries").also { manifestNode.appendChild(it) }
                    val hasGmsCoreQuery = (0 until queriesNode.getElementsByTagName("package").length)
                        .mapNotNull { queriesNode.getElementsByTagName("package").item(it) as? Element }
                        .any { it.getAttribute("android:name") == GMS_CORE_PACKAGE }
                    if (!hasGmsCoreQuery) {
                        queriesNode.appendChild(
                            document.createElement("package").apply {
                                setAttribute("android:name", GMS_CORE_PACKAGE)
                            },
                        )
                    }

                    val hasFakeSignaturePermission = (0 until document.getElementsByTagName("uses-permission").length)
                        .mapNotNull { document.getElementsByTagName("uses-permission").item(it) as? Element }
                        .any { it.getAttribute("android:name") == "org.microg.gms.permission.FAKE_PACKAGE_SIGNATURE" }
                    if (!hasFakeSignaturePermission) {
                        manifestNode.appendChild(
                            document.createElement("uses-permission").apply {
                                setAttribute("android:name", "org.microg.gms.permission.FAKE_PACKAGE_SIGNATURE")
                            },
                        )
                    }

                    applicationNode.appendChild(
                        document.createElement("meta-data").apply {
                            setAttribute("android:name", "$GMS_CORE_PACKAGE.SPOOFED_PACKAGE_NAME")
                            setAttribute("android:value", ORIGINAL_PACKAGE_NAME)
                        },
                    )
                    applicationNode.appendChild(
                        document.createElement("meta-data").apply {
                            setAttribute("android:name", "$GMS_CORE_PACKAGE.SPOOFED_PACKAGE_SIGNATURE")
                            setAttribute("android:value", "24bb24c05e47e0aefa68a58a766179d9b613a600")
                        },
                    )
                    applicationNode.appendChild(
                        document.createElement("meta-data").apply {
                            setAttribute("android:name", "app.revanced.MICROG_PACKAGE_NAME")
                            setAttribute("android:value", GMS_CORE_PACKAGE)
                        },
                    )
                }
            }
        },
    )

    execute {
        OriginalPackageNameFingerprint.method.addInstructions(
            0,
            "const-string v0, \"$ORIGINAL_PACKAGE_NAME\"\nreturn-object v0",
        )

        GmsCoreVendorGroupFingerprint.method.addInstructions(
            0,
            "const-string v0, \"$GMS_CORE_VENDOR_GROUP\"\nreturn-object v0",
        )

        GooglePhotosHomeActivityOnCreateFingerprint.method.addInstruction(
            0,
            "invoke-static/range { p0 .. p0 }, $EXTENSION_CLASS->checkGmsCore(Landroid/app/Activity;)V",
        )

        ServiceCheckFingerprint.method.addInstruction(0, "return-void")

        // Maps SDK availability check (GoogleApiAvailabilityLight.isGooglePlayServicesAvailable) â€”
        // return 0 (SUCCESS) so map/place features initialize under MicroG (ReVanced parity;
        // verified to resolve on 7.90.0 as Lbnut->b(Context, I)I).
        IsGooglePlayServicesAvailableFingerprint.methodOrNull?.let { method ->
            method.addInstruction(0, "return v0")
            method.addInstruction(0, "const/4 v0, 0x0")
        }

        AccountValidityMonitorCheckFingerprint.method.addInstruction(0, "return-void")

        FrictionlessEligibilityFingerprint.method.apply {
            val instructions = implementation?.instructions
                ?: throw PatchException("Frictionless eligibility method has no implementation.")
            val clearSelectedAccountIndex = instructions.indexOfFirst { instruction ->
                ((instruction as? ReferenceInstruction)?.reference as? MethodReference)?.let { ref ->
                    ref.name == "o" && ref.returnType == "V" && ref.parameterTypes.toList() == listOf("I")
                } == true
            }
            if (clearSelectedAccountIndex < 0) throw PatchException("Could not find selected account clear call.")

            val clearInstruction = instructions[clearSelectedAccountIndex]
            val accountHandlerClass = ((clearInstruction as ReferenceInstruction)
                .reference as MethodReference).definingClass
            val receiverRegister = when (clearInstruction) {
                is Instruction35c -> clearInstruction.registerC
                is Instruction3rc -> clearInstruction.startRegister
                else -> throw PatchException("Unexpected clear selected account instruction: ${clearInstruction.opcode}")
            }

            replaceInstruction(
                clearSelectedAccountIndex,
                "invoke-virtual {v$receiverRegister}, $accountHandlerClass->p()V",
            )
        }

        fun transform(string: String): String? =
            GMS_STRING_REPLACEMENTS[string]
                ?: transformAppPackageString(string)
                ?: when {
                    string == "com.google.android.libraries.photos.api.mars" -> resolvedMarsAuthority
                    string == LEGACY_MARS_AUTHORITY -> resolvedMarsAuthority
                    string.startsWith("content://") -> transformContentUri(string)
                    else -> null
                }

        getAllClassesWithStrings().forEach { classDef ->
            if (classDef.type == EXTENSION_CLASS) return@forEach

            val hasMatch = classDef.methods.any { method ->
                method.implementation?.instructions?.any { instruction ->
                    val string = ((instruction as? Instruction21c)?.reference as? StringReference)?.string
                    string != null && transform(string) != null
                } == true
            }
            if (!hasMatch) return@forEach

            val mutableClass by lazy { mutableClassDefBy(classDef) }
            classDef.methods.forEach { method ->
                val mutableMethod = mutableClass.methods.firstOrNull {
                    it.name == method.name &&
                        it.returnType == method.returnType &&
                        it.parameterTypes.toList() == method.parameterTypes.toList()
                } ?: return@forEach

                val replacements = mutableMethod.implementation?.instructions
                    ?.mapIndexedNotNull { index, instruction ->
                        val string = ((instruction as? Instruction21c)?.reference as? StringReference)?.string
                            ?: return@mapIndexedNotNull null
                        val transformed = transform(string) ?: return@mapIndexedNotNull null

                        index to BuilderInstruction21c(
                            Opcode.CONST_STRING,
                            instruction.registerA,
                            ImmutableStringReference(transformed),
                        )
                    }
                    .orEmpty()

                replacements.forEach { (index, replacement) ->
                    mutableMethod.replaceInstruction(index, replacement)
                }
            }
        }
    }
}

private fun transformAppPackageString(string: String): String? =
    when (string) {
        in APP_PERMISSIONS, in APP_AUTHORITIES -> string.prefixOrReplaceAppPackage()
        else -> null
    }

private fun transformContentUri(string: String): String? {
    val authorityStart = "content://".length
    val authorityEnd = string.indexOf('/', authorityStart).let { if (it == -1) string.length else it }
    val authority = string.substring(authorityStart, authorityEnd)

    val replacement = when {
        authority in APP_AUTHORITIES -> authority.prefixOrReplaceAppPackage()
        authority == "com.google.android.libraries.photos.api.mars" -> resolvedMarsAuthority
        authority == LEGACY_MARS_AUTHORITY -> resolvedMarsAuthority
        authority == "com.google.android.gms" -> GMS_CORE_PACKAGE
        authority in GMS_AUTHORITIES -> authority.replace("com.google", GMS_CORE_VENDOR_GROUP)
        authority == "subscribedfeeds" -> "$GMS_CORE_VENDOR_GROUP.android.gsf.subscribedfeeds"
        else -> return null
    }

    return string.replaceRange(authorityStart, authorityEnd, replacement)
}

private fun String.prefixOrReplaceAppPackage(): String =
    if (startsWith(ORIGINAL_PACKAGE_NAME)) {
        replace(ORIGINAL_PACKAGE_NAME, resolvedPackageName)
    } else {
        "$resolvedPackageName.$this"
    }

private fun marsAuthorityFor(packageName: String) = "$packageName.api.mars"
