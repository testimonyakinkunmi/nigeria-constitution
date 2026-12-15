# R8 Full Mode Rules for Constitution NG
# Note: play-services-ads and Room include their own consumer rules; avoid blanket wildcards.

-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Kotlinx Serialization
-keepclassmembers class kotlinx.serialization.json.** { *; }
-keep,includedescriptorclasses class com.aistudio.constitutionng.core.model.**$$serializer { *; }
-keepclassmembers class com.aistudio.constitutionng.core.model.** {
    *** Companion;
}

# Preserve ConstitutionSeeder expected reflect/constructor compatibility if needed
-keep class com.aistudio.constitutionng.core.data.local.** { *; }
