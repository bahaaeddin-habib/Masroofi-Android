# Masroofi ProGuard / R8 rules

# Preserve generic signatures, annotations, and inner class metadata for DI & serialization
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Room entities, DAOs, and database subclasses
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep @androidx.room.Dao class * { *; }
-dontwarn androidx.room.paging.**

# Hilt / Dagger generated classes
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep @dagger.hilt.android.lifecycle.HiltViewModel class * extends androidx.lifecycle.ViewModel { *; }
-keep class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keepnames class * extends androidx.lifecycle.ViewModel
-keep class com.masroofy.**_Factory { *; }
-keep class com.masroofy.**_MembersInjector { *; }
-keep class com.masroofy.**_HiltModules* { *; }
-keep class hilt_aggregated_deps.** { *; }
-keep class dagger.hilt.internal.aggregatedroot.codegen.** { *; }

# Firebase Auth / Firestore / Credential Manager reflection & models
-keepclassmembers class com.google.firebase.** { *; }
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.PropertyName <methods>;
}
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn com.google.android.gms.**
-dontwarn javax.annotation.**

# Android system entry points (NotificationListenerService & AppWidgetProvider)
-keep public class com.masroofy.presentation.widget.BankNotificationListenerService { *; }
-keep public class com.masroofy.presentation.widget.MasroofiWidgetProvider { *; }
-keep public class com.masroofy.presentation.MainActivity { *; }
-keep public class com.masroofy.MasrofyApplication { *; }
