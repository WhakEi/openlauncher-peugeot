# The AIR parcelable and its interface must keep their exact names: AutoCan
# (com.hcn.autocan) marshals them across Binder by class/descriptor name.
-keep class com.hcn.autocan.** { *; }
