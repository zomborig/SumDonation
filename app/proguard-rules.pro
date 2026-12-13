# too many wanrings
-dontwarn com.sumup.**
-dontwarn javax.naming.**
-dontwarn org.joda.**

# AGPBI: {"kind":"warning","text":"The method `com.sumup.observabilitylib.core.LogParameterValue com.sumup.base.analytics.observability.ObservabilityExtensionsKt.observabilityStringValueOrEmpty(java.lang.String)` does not type check and will be assumed to be unreachable.","sources":[{}],"tool":"R8"}
-keep class com.sumup.observabilitylib.core.LogParameterValue { *; }
-keep class com.sumup.base.analytics.observability.** { *; }
-keepnames class com.sumup.observabilitylib.** { *; }
-keepnames class com.sumup.base.analytics.observability.** { *; }
