# support-design
-dontwarn android.support.design.**
-keep class android.support.design.** { *; }
-keep interface android.support.design.** { *; }
-keep public class android.support.design.R$* { *; }
-ignorewarnings

# support v4
-keep class android.support.v4.** { *; }
-keep interface android.support.v4.** { *; }


# support-v7-appcompat
-keep public class android.support.v7.widget.** { *; }
-keep public class android.support.v7.internal.widget.** { *; }
-keep public class android.support.v7.internal.view.menu.** { *; }

# Glide
-keep public class * implements com.bumptech.glide.module.GlideModule
-keep public class * extends com.bumptech.glide.module.AppGlideModule
-keep public enum com.bumptech.glide.load.ImageHeaderParser$** {
 **[] $VALUES;
 public *;
}

# OkHttp
-keepattributes Signature
-keepattributes *Annotation*
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }
-dontwarn okhttp3.**
-keep class com.amazic.ads.** { *; }
-keep class com.amazic.library.** { *; }
-keep class retrofit2.** { *; }
-keep interface retrofit2.** { *; }
-dontwarn retrofit2.**
-keep class com.romanticstickers.love.stickers.wasticker.couple.model.** { *; }

-keep class * implements dagger.hilt.EntryPoint

-keep public class * extends androidx.fragment.app.Fragment {
    public <init>();
}

-keep public class * extends androidx.appcompat.app.AppCompatActivity {
    public <init>();
}

-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

-keep class com.google.gson.** { *; }
-dontwarn com.google.gson.**

# Logging interceptor
-keep class okhttp3.internal.** { *; }
-dontwarn okhttp3.internal.**

# KOTLIN & COROUTINES
-keep class kotlin.** { *; }
-dontwarn kotlin.**

-keep class kotlinx.coroutines.** { *; }
-dontwarn kotlinx.coroutines.**


# ==================== APP: models (Gson / reflection) ====================
-keep class com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.model.** { *; }
-keep class com.romanticstickers.love.stickers.wasticker.couple.ui.defaut_ui.language.model.** { *; }
-keep class com.romanticstickers.love.stickers.wasticker.couple.retrofit.** { *; }

# ViewModel tao bang reflection (ViewModelFactory.getDeclaredConstructor().newInstance())
-keep class * extends androidx.lifecycle.ViewModel { <init>(...); }
-keep class * extends androidx.lifecycle.AndroidViewModel { <init>(...); }

# ==================== Attributes ====================
-keepattributes Signature, InnerClasses, EnclosingMethod, Exceptions
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations, AnnotationDefault
-keepattributes SourceFile, LineNumberTable
-renamesourcefileattribute SourceFile

# ==================== Gson ====================
-keep class * extends com.google.gson.TypeAdapter
-keep class * implements com.google.gson.TypeAdapterFactory
-keep class * implements com.google.gson.JsonSerializer
-keep class * implements com.google.gson.JsonDeserializer
-keep class * extends com.google.gson.reflect.TypeToken { *; }
-keep class com.google.common.reflect.TypeToken { *; }
-keep class * extends com.google.common.reflect.TypeToken { *; }

# ==================== Retrofit ====================
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-dontwarn kotlin.Unit
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation

# ==================== Enum / Parcelable / Serializable ====================
-keepclassmembers enum * { public static **[] values(); public static ** valueOf(java.lang.String); }
-keepclassmembers class * implements android.os.Parcelable { public static final ** CREATOR; }
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}

# ==================== Hilt / Dagger ====================
-keep class dagger.hilt.** { *; }
-keep class * extends dagger.hilt.android.internal.managers.ViewComponentManager$FragmentContextWrapper { *; }
-keep @dagger.hilt.android.AndroidEntryPoint class *
-keep @dagger.hilt.android.HiltAndroidApp class *
-keep @dagger.hilt.android.lifecycle.HiltViewModel class * { *; }
-dontwarn dagger.hilt.**

# ==================== Room ====================
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-dontwarn androidx.room.paging.**

# ==================== WorkManager ====================
-keep class * extends androidx.work.ListenableWorker { public <init>(android.content.Context, androidx.work.WorkerParameters); }

# ==================== Navigation / DataBinding / ViewBinding ====================
-keep class * extends androidx.navigation.Navigator { *; }
-keepclassmembers class * extends androidx.viewbinding.ViewBinding { public static *** inflate(...); public static *** bind(android.view.View); }
-keep class androidx.databinding.** { *; }
-dontwarn androidx.databinding.**

# ==================== EventBus ====================
-keepclassmembers class * { @org.greenrobot.eventbus.Subscribe <methods>; }
-keep enum org.greenrobot.eventbus.ThreadMode { *; }
-keep class org.greenrobot.eventbus.** { *; }
-dontwarn org.greenrobot.eventbus.**

# ==================== Lottie ====================
-keep class com.airbnb.lottie.** { *; }
-dontwarn com.airbnb.lottie.**

# ==================== Glide ====================
-keep class com.bumptech.glide.** { *; }
-keep class * extends com.bumptech.glide.module.AppGlideModule { <init>(...); }
-keep class * extends com.bumptech.glide.module.LibraryGlideModule
-dontwarn com.bumptech.glide.**

# ==================== Firebase / Google Play services ====================
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-keepclassmembers class * { @com.google.firebase.firestore.PropertyName <fields>; @com.google.firebase.firestore.PropertyName <methods>; }
-keep class com.google.firebase.crashlytics.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**

# ==================== Google Play: review / app update ====================
-keep class com.google.android.play.core.** { *; }
-dontwarn com.google.android.play.core.**

# ==================== Ads: AdMob + mediation ====================
-keep class com.google.android.gms.ads.** { *; }
-keep class com.facebook.ads.** { *; }
-keep class com.facebook.** { *; }
-keep class com.applovin.** { *; }
-keep class com.vungle.** { *; }
-keep class com.ironsource.** { *; }
-keep class com.unity3d.** { *; }
-keep class com.bytedance.sdk.** { *; }
-keep class com.bykv.** { *; }
-keep class com.pgl.** { *; }
-keep class com.mbridge.** { *; }
-keep class com.mintegral.** { *; }
-keep class com.google.ads.mediation.** { *; }
-dontwarn com.facebook.**
-dontwarn com.applovin.**
-dontwarn com.vungle.**
-dontwarn com.ironsource.**
-dontwarn com.unity3d.**
-dontwarn com.bytedance.**
-dontwarn com.bykv.**
-dontwarn com.mbridge.**

# ==================== Shimmer / indicator / animators ====================
-keep class com.facebook.shimmer.** { *; }
-keep class me.relex.circleindicator.** { *; }
-keep class jp.wasabeef.recyclerview.** { *; }
-dontwarn me.relex.**
-dontwarn jp.wasabeef.**

# ==================== Khac ====================
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# ==================== Retrofit 2.9.0 + R8 full mode (suspend fun) ====================
# Fix ClassCastException trong retrofit2 onResponse
-keep interface com.romanticstickers.love.stickers.wasticker.couple.retrofit.ApiService { *; }
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep class retrofit2.KotlinExtensions { *; }
-keep class retrofit2.KotlinExtensions$* { *; }
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}

# Retrofit 2.9.0 + R8 full mode: keep generic return types of suspend API methods
-if interface * { @retrofit2.http.* <methods>; }
-keep,allowobfuscation interface <1>
-if interface * { @retrofit2.http.* public *** *(...); }
-keep,allowoptimization,allowshrinking,allowobfuscation class <3>
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-keep,allowobfuscation,allowshrinking class retrofit2.Response

# VIFarmer ads lib (fetches ad ids via Retrofit/Gson; must not be obfuscated/stripped)
-keep class com.vifarmer.ads.lib.** { *; }
-keep interface com.vifarmer.ads.lib.** { *; }
-dontwarn com.vifarmer.ads.lib.**

# VIFarmer ads lib: keep the whole library package tree (not only ads.lib)
-keep class com.vifarmer.** { *; }
-keep interface com.vifarmer.** { *; }
-keepclassmembers class com.vifarmer.** { *; }
-keepclassmembers enum com.vifarmer.** { *; }
-dontwarn com.vifarmer.**
